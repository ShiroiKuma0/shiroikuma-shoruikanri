/*
 * 白い熊 fork: the bytes an installed app is copied out as.
 *
 * An app of one APK is that file. An app of a base APK and split APKs is an ".apks": a ZIP that
 * stores them uncompressed, laid out here without ever being written to disk. The image is a row
 * of segments - headers built in memory, and the APK files themselves - so its size is known
 * before a byte is read (sizeOf), and any position of it can be read (read).
 *
 * Plain Java with no Android class in it, so that it can be compiled and checked on the PC:
 * build an image over a few files, write it out, and test it with "unzip -t".
 */

package me.zhanghai.android.files.provider.apps;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.zip.CRC32;

public final class ApksImage implements Closeable {
    private static final long MAX_32 = 0xFFFFFFFFL;
    private static final int MAX_16 = 0xFFFF;
    // Bit 11: the entry names are UTF-8.
    private static final int FLAGS = 0x0800;

    private static final class Segment {
        final byte[] bytes;
        final File file;
        final long offset;
        final long length;
        RandomAccessFile opened;

        Segment(byte[] bytes, File file, long offset, long length) {
            this.bytes = bytes;
            this.file = file;
            this.offset = offset;
            this.length = length;
        }
    }

    private final List<Segment> segments;
    private final long size;
    private boolean closed;

    private ApksImage(List<Segment> segments, long size) {
        this.segments = segments;
        this.size = size;
    }

    /** The image of one file as it is. */
    public static ApksImage ofFile(File file) {
        List<Segment> segments = new ArrayList<>();
        long length = file.length();
        segments.add(new Segment(null, file, 0, length));
        return new ApksImage(segments, length);
    }

    /** The size of the ".apks" of these files, without reading them. */
    public static long sizeOf(List<File> files) throws IOException {
        return layout(files, null, null);
    }

    /** The ".apks" of these files. Reads every file once, for its checksum. */
    public static ApksImage ofBundle(List<File> files) throws IOException {
        long[] checksums = new long[files.size()];
        byte[] buffer = new byte[1 << 16];
        for (int i = 0; i < checksums.length; ++i) {
            CRC32 crc = new CRC32();
            try (InputStream stream = new FileInputStream(files.get(i))) {
                int read;
                while ((read = stream.read(buffer)) != -1) {
                    if (Thread.interrupted()) {
                        throw new InterruptedIOException();
                    }
                    crc.update(buffer, 0, read);
                }
            }
            checksums[i] = crc.getValue();
        }
        List<Segment> segments = new ArrayList<>();
        long size = layout(files, checksums, segments);
        return new ApksImage(segments, size);
    }

    private static long layout(List<File> files, long[] checksums, List<Segment> out)
            throws IOException {
        int count = files.size();
        long[] offsets = new long[count];
        long[] sizes = new long[count];
        byte[][] names = new byte[count][];
        int[] times = new int[count];
        long position = 0;
        for (int i = 0; i < count; ++i) {
            File file = files.get(i);
            long fileSize = file.length();
            if (fileSize >= MAX_32) {
                throw new IOException(file + " is too large for an APKS");
            }
            byte[] name = file.getName().getBytes(StandardCharsets.UTF_8);
            offsets[i] = position;
            sizes[i] = fileSize;
            names[i] = name;
            times[i] = dosTime(file.lastModified());
            if (out != null) {
                ByteBuffer header = buffer(30 + name.length);
                header.putInt(0x04034b50);
                header.putShort((short) 10);
                header.putShort((short) FLAGS);
                header.putShort((short) 0);
                header.putInt(times[i]);
                header.putInt((int) checksums[i]);
                header.putInt((int) fileSize);
                header.putInt((int) fileSize);
                header.putShort((short) name.length);
                header.putShort((short) 0);
                header.put(name);
                out.add(new Segment(header.array(), null, position, header.capacity()));
                out.add(new Segment(null, file, position + header.capacity(), fileSize));
            }
            position += 30 + name.length + fileSize;
        }
        long directoryOffset = position;
        for (int i = 0; i < count; ++i) {
            boolean farOffset = offsets[i] >= MAX_32;
            int extra = farOffset ? 12 : 0;
            int length = 46 + names[i].length + extra;
            if (out != null) {
                ByteBuffer header = buffer(length);
                header.putInt(0x02014b50);
                header.putShort((short) 45);
                header.putShort((short) (farOffset ? 45 : 10));
                header.putShort((short) FLAGS);
                header.putShort((short) 0);
                header.putInt(times[i]);
                header.putInt((int) checksums[i]);
                header.putInt((int) sizes[i]);
                header.putInt((int) sizes[i]);
                header.putShort((short) names[i].length);
                header.putShort((short) extra);
                header.putShort((short) 0);
                header.putShort((short) 0);
                header.putShort((short) 0);
                header.putInt(0);
                header.putInt((int) (farOffset ? MAX_32 : offsets[i]));
                header.put(names[i]);
                if (farOffset) {
                    header.putShort((short) 1);
                    header.putShort((short) 8);
                    header.putLong(offsets[i]);
                }
                out.add(new Segment(header.array(), null, position, length));
            }
            position += length;
        }
        long directorySize = position - directoryOffset;
        boolean zip64 = count >= MAX_16 || directoryOffset >= MAX_32 || directorySize >= MAX_32;
        if (zip64) {
            if (out != null) {
                ByteBuffer record = buffer(76);
                record.putInt(0x06064b50);
                record.putLong(44);
                record.putShort((short) 45);
                record.putShort((short) 45);
                record.putInt(0);
                record.putInt(0);
                record.putLong(count);
                record.putLong(count);
                record.putLong(directorySize);
                record.putLong(directoryOffset);
                record.putInt(0x07064b50);
                record.putInt(0);
                record.putLong(position);
                record.putInt(1);
                out.add(new Segment(record.array(), null, position, 76));
            }
            position += 76;
        }
        if (out != null) {
            ByteBuffer end = buffer(22);
            end.putInt(0x06054b50);
            end.putShort((short) 0);
            end.putShort((short) 0);
            end.putShort((short) Math.min(count, MAX_16));
            end.putShort((short) Math.min(count, MAX_16));
            end.putInt((int) Math.min(directorySize, MAX_32));
            end.putInt((int) Math.min(directoryOffset, MAX_32));
            end.putShort((short) 0);
            out.add(new Segment(end.array(), null, position, 22));
        }
        position += 22;
        return position;
    }

    private static ByteBuffer buffer(int length) {
        return ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
    }

    // The time in the low 16 bits and the date in the high ones, which is the order the two
    // fields have in a ZIP header.
    private static int dosTime(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(millis);
        int year = calendar.get(Calendar.YEAR);
        if (year < 1980) {
            return (1 << 21) | (1 << 16);
        }
        int date = ((year - 1980) << 9) | ((calendar.get(Calendar.MONTH) + 1) << 5)
                | calendar.get(Calendar.DAY_OF_MONTH);
        int time = (calendar.get(Calendar.HOUR_OF_DAY) << 11) | (calendar.get(Calendar.MINUTE) << 5)
                | (calendar.get(Calendar.SECOND) >> 1);
        return (date << 16) | time;
    }

    public long size() {
        return size;
    }

    /** Reads up to length bytes at position; -1 at the end of the image. */
    public synchronized int read(long position, byte[] destination, int offset, int length)
            throws IOException {
        if (closed) {
            throw new IOException("Closed");
        }
        if (length == 0) {
            return 0;
        }
        if (position >= size) {
            return -1;
        }
        for (Segment segment : segments) {
            long inSegment = position - segment.offset;
            if (inSegment < 0 || inSegment >= segment.length) {
                continue;
            }
            int count = (int) Math.min(length, segment.length - inSegment);
            if (segment.bytes != null) {
                System.arraycopy(segment.bytes, (int) inSegment, destination, offset, count);
                return count;
            }
            if (segment.opened == null) {
                segment.opened = new RandomAccessFile(segment.file, "r");
            }
            segment.opened.seek(inSegment);
            int read = segment.opened.read(destination, offset, count);
            if (read <= 0) {
                throw new IOException(segment.file + " ended early");
            }
            return read;
        }
        throw new IOException("No segment at " + position);
    }

    public InputStream newInputStream() {
        return new InputStream() {
            private long position;

            @Override
            public int read() throws IOException {
                byte[] one = new byte[1];
                int read = read(one, 0, 1);
                return read == -1 ? -1 : one[0] & 0xFF;
            }

            @Override
            public int read(byte[] destination, int offset, int length) throws IOException {
                int read = ApksImage.this.read(position, destination, offset, length);
                if (read > 0) {
                    position += read;
                }
                return read;
            }

            @Override
            public void close() throws IOException {
                ApksImage.this.close();
            }
        };
    }

    @Override
    public synchronized void close() throws IOException {
        closed = true;
        IOException failure = null;
        for (Segment segment : segments) {
            if (segment.opened != null) {
                try {
                    segment.opened.close();
                } catch (IOException e) {
                    failure = e;
                }
                segment.opened = null;
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
