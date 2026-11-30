package com.group14.common.protocol;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Frame = 4 byte do dai (signed int, big-endian) + JSON UTF-8. Contract V2 muc 2. */
public final class Frames {
    public static final int MAX_BYTES = 1_048_576;

    private Frames() {
    }

    /** Tra null khi dau ben kia dong ket noi dung ranh gioi frame. Loi framing nem MalformedFrameException. */
    public static String read(DataInputStream in) throws IOException {
        int first = in.read();
        if (first < 0) {
            return null;
        }
        int length;
        try {
            length = (first << 24) | (in.readUnsignedByte() << 16) | (in.readUnsignedByte() << 8) | in.readUnsignedByte();
        } catch (EOFException e) {
            throw new MalformedFrameException("EOF trong header frame");
        }
        if (length < 1 || length > MAX_BYTES) {
            throw new MalformedFrameException("Do dai frame ngoai [1, " + MAX_BYTES + "]: " + length);
        }
        byte[] body = new byte[length];
        try {
            in.readFully(body);
        } catch (EOFException e) {
            throw new MalformedFrameException("EOF giua frame");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body)).toString();
        } catch (CharacterCodingException e) {
            throw new MalformedFrameException("Frame khong phai UTF-8 hop le");
        }
    }

    public static void write(DataOutputStream out, String json) throws IOException {
        write(out, json.getBytes(StandardCharsets.UTF_8));
    }

    /** Body da ma hoa UTF-8 (client kiem do dai truoc khi xep hang). */
    public static void write(DataOutputStream out, byte[] body) throws IOException {
        if (body.length < 1 || body.length > MAX_BYTES) {
            throw new IOException("Frame gui di vuot gioi han: " + body.length + " byte");
        }
        out.writeInt(body.length);
        out.write(body);
        out.flush();
    }

    /** Framing hong, khong khoi phuc an toan duoc: ben nhan dong ket noi. */
    public static final class MalformedFrameException extends IOException {
        public MalformedFrameException(String message) {
            super(message);
        }
    }
}
