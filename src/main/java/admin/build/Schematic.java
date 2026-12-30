package admin.build;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Reads Sponge .schem files (versions 2 and 3, as saved by WorldEdit). */
record Schematic(int width, int height, int length, String[] blocks) {
    static final int MAX = 500_000;

    static Schematic read(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(Files.newInputStream(file))))) {
            if (in.readByte() != 10) throw new IOException("not a schematic");
            in.readUTF();
            Map<?, ?> root = (Map<?, ?>) tag(in, 10);
            if (root.get("Schematic") instanceof Map<?, ?> inner) root = inner;
            int w = ((Number) root.get("Width")).intValue() & 0xFFFF;
            int h = ((Number) root.get("Height")).intValue() & 0xFFFF;
            int l = ((Number) root.get("Length")).intValue() & 0xFFFF;
            long size = (long) w * h * l;
            if (size > MAX) throw new IOException("too big (max " + MAX + " blocks)");
            Map<?, ?> source = root.get("Blocks") instanceof Map<?, ?> b ? b : root;
            Map<?, ?> palette = (Map<?, ?>) source.get("Palette");
            byte[] data = (byte[]) source.get(source.containsKey("Data") ? "Data" : "BlockData");
            Map<Integer, String> names = new HashMap<>();
            palette.forEach((k, v) -> names.put((Integer) v, (String) k));
            String[] blocks = new String[(int) size];
            for (int i = 0, p = 0; i < blocks.length; i++) {
                int value = 0, shift = 0, next;
                do {
                    next = data[p++];
                    value |= (next & 127) << shift;
                    shift += 7;
                } while ((next & 128) != 0);
                blocks[i] = names.get(value);
            }
            return new Schematic(w, h, l, blocks);
        } catch (RuntimeException e) {
            throw new IOException("unsupported or damaged file");
        }
    }

    private static Object tag(DataInputStream in, int type) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: { byte[] a = new byte[length(in)]; in.readFully(a); return a; }
            case 8: return in.readUTF();
            case 9: {
                int child = in.readByte(), n = in.readInt();
                List<Object> list = new ArrayList<>();
                for (int i = 0; i < n; i++) list.add(tag(in, child));
                return list;
            }
            case 10: {
                Map<String, Object> map = new HashMap<>();
                for (int t = in.readByte(); t != 0; t = in.readByte()) {
                    String key = in.readUTF();
                    map.put(key, tag(in, t));
                }
                return map;
            }
            case 11: { int[] a = new int[length(in)]; for (int i = 0; i < a.length; i++) a[i] = in.readInt(); return a; }
            case 12: { long[] a = new long[length(in)]; for (int i = 0; i < a.length; i++) a[i] = in.readLong(); return a; }
            default: throw new IOException("bad tag " + type);
        }
    }

    private static int length(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > 8_000_000) throw new IOException("bad length");
        return n;
    }
}
