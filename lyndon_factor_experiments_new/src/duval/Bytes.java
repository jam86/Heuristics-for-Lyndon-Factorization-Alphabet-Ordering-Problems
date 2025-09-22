package duval;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import static java.util.Arrays.copyOf;

public class Bytes implements Iterable<Byte> {
    private byte[] data = null;
    private int reserved = 0;
    private final int insertionReserveLen = 100;

    public Bytes(byte[] data) {
        this.data = data;
    }

    public Bytes(Bytes other) {
        _copy(other);
    }

    public Bytes() {
        _reserve(insertionReserveLen);
    }

    public Bytes(int len) {
        _reserve(len);
    }

    public Bytes(String data) {
        this.data = data.getBytes(StandardCharsets.UTF_8);
    }

    public static String byteToRepresentableHex(ArrayList<Byte> asTotalOrdering) {
        StringBuilder sb = new StringBuilder();
        for (Iterator<Byte> iterator = asTotalOrdering.iterator(); iterator.hasNext(); ) {
            Byte b = iterator.next();
            sb.append(byteToRepresentableHex(b));
            if (iterator.hasNext()) {
                sb.append(",");
            }
        }
        return sb.toString();
    }

    public String toRepresentableHex() {
        StringBuilder sb = new StringBuilder();
        byte[] data = this._getDataWithoutReserved();
        int index = 0;
        for (byte b : data) {
            sb.append(byteToRepresentableHex(b));
            if (index != data.length - 1) {
                sb.append(",");
            }
            index++;
        }

        return sb.toString();
    }

    private void _reserve(int len) {
        if (data == null) {
            data = new byte[len];
        } else {
            this.data = copyOf(this.data, this.length() + len);
        }
        reserved = len;
    }

    private void _copy(Bytes other) {
        this.data = copyOf(other.data, other.length());
        this.reserved = other.reserved;
    }

    public void append(byte b) {
        if (reserved == 0) {
            _reserve(insertionReserveLen);
        }

        this.data[this.data.length - this.reserved] = b;
        this.reserved -= 1;
    }

    public void append(byte[] bytes) {
        for (byte b : bytes) {
            this.append(b);
        }
    }

    public void append(Bytes copyOfRange) {
        if (reserved < copyOfRange.length()) {
            _reserve(copyOfRange.length());
        }

        for (int i = 0; i < copyOfRange.length(); i++) {
            append(copyOfRange.get(i));
        }
    }

    public void append(int pos, Byte b) {
        if (pos < this.length()) {
            if (reserved == 0) {
                _reserve(insertionReserveLen);
            }
            System.arraycopy(data, pos, data, pos + 1, this.length() - pos);
            data[pos] = b;
            this.reserved -= 1;
        } else {
            append(b);
        }
    }

    @Override
    public boolean equals(Object otherObj) {
        if (!(otherObj instanceof Bytes)) {
            return false;
        }
        Bytes other = (Bytes) otherObj;
        if (this.length() != other.length()) {
            return false;
        }
        int endPos = this.length();
        return Arrays.compare(this.data, 0, endPos, other.data, 0, endPos) == 0;
    }

    public int length() {
        return data.length - reserved;
    }

    public Byte get(int i) {
        if (i >= this.length()) {
            throw new IndexOutOfBoundsException();
        }
        return data[i];
    }

    private byte[] _getDataWithoutReserved() {
        return Arrays.copyOfRange(this.data, 0, this.length());
    }

    public byte[] toArray() {
        return _getDataWithoutReserved();
    }

    public void copyToArray(byte[] arr, int pos) {
        System.arraycopy(this.data, 0, arr, pos, this.length());
    }

    public Bytes slice(int from, int to) {
        return new Bytes(Arrays.copyOfRange(this.data, from, to));
    }

    @Override
    public Iterator<Byte> iterator() {
        return new Iterator<>() {
            int i = 0;

            @Override
            public boolean hasNext() {
                return i < data.length - reserved;
            }

            @Override
            public Byte next() {
                return data[i++];
            }
        };
    }

    public String toString() {
        return new String(this._getDataWithoutReserved(), StandardCharsets.UTF_8);
    }

    public static String byteToRepresentableHex(Byte b) {
        // intentionally exclude 32 (space), and [ (91), ] (93), { (123), } (125)
        // to make formatting data files easier
        if (b >= 33 && b <= 126 && b != 91 && b != 93 && b != 123 && b != 125) {
            return (String.valueOf((char)b.byteValue()));
        } else {
            return ("0x" + String.format("%02x", b));
        }
    }

    public static String byteArrayToRepresentableHex(Iterable<Byte> bs) {
        ArrayList<String> sb = new ArrayList<>();
        for (Iterator<Byte> iterator = bs.iterator(); iterator.hasNext(); ) {
            Byte b = iterator.next();
            sb.add(byteToRepresentableHex(b));
        }
        return sb.toString();
    }

    public int indexOf(int ch, int from) {
        if (from >= this.length()) {
            throw new IndexOutOfBoundsException();
        }
        for (int i = from; i < this.length(); i++) {
            if (this.data[i] == ch) {
                return i;
            }
        }
        return -1;
    }

    public int indexOf(Bytes pattern, int from) {
        if (from >= this.length()) {
            throw new IndexOutOfBoundsException();
        }
        int patternLen = pattern.length();
        if (patternLen == 1) {
            return indexOf(pattern.get(0), from);
        } else if (patternLen == 0) {
            throw new IllegalArgumentException();
        }

        int[] prefixCounts = new int[patternLen];
        int i, j;
        for (i = 1, j = 0; i < patternLen; i++) {
            if (pattern.get(j).equals(pattern.get(i))) {
                j++;
            } else {
                j = 0;
            }
            prefixCounts[i] = j;
        }

        for (i = from; i < this.length(); i++) {
            int match = i;
            if (this.data[i] == pattern.get(0)) {
                i++;
                j = 1;
                while (i < this.length() && j < patternLen && this.data[i] == pattern.get(j)) {
                    i++;
                    j++;
                }

                if (j == pattern.length()) {
                    return match;
                }

                if (i < this.length() && j < patternLen && this.data[i] != pattern.get(j)) {
                    i += j - prefixCounts[j - 1] - 1;
                    if (i >= this.length()) {
                        break;
                    }
                }
            }
        }

        return -1;
    }

    public void reverse() {
        byte temp;
        int begin = 0;
        int end = this.length() - 1;
        while (begin < end) {
            temp = this.data[begin];
            this.data[begin] = this.data[end];
            this.data[end] = temp;
            begin++;
            end--;
        }
    }

    public void set(int i, Byte b) {
        this.data[i] = b;
    }
}
