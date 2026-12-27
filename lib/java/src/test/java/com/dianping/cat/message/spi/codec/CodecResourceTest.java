package com.dianping.cat.message.spi.codec;

import com.dianping.cat.message.internal.DefaultEvent;
import com.dianping.cat.message.internal.DefaultTransaction;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.spi.internal.DefaultMessageTree;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.buffer.UnpooledByteBufAllocator;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.*;

public class CodecResourceTest {
    @Test
    public void failedPlainTextEncodingReleasesThePartialFrame() {
        class FailingCodec extends PlainTextMessageCodec {
            ByteBuf partial;

            @Override
            protected int encodeHeader(MessageTree tree, ByteBuf buf) {
                partial = buf;
                throw new IllegalStateException("broken header");
            }
        }
        FailingCodec codec = new FailingCodec();
        assertThrows(IllegalStateException.class, () -> codec.encode(new DefaultMessageTree()));
        assertEquals(0, codec.partial.refCnt());
    }

    @Test
    public void nativeEncodingReleasesTheFrameOnError() {
        var pool = PooledByteBufAllocator.DEFAULT;
        DefaultMessageTree tree = new DefaultMessageTree() {
            @Override
            public String getDomain() {
                throw new AssertionError("broken header");
            }
        };
        long pinned = pool.pinnedHeapMemory() + pool.pinnedDirectMemory();
        assertThrows(AssertionError.class, () -> new NativeMessageCodec().encode(tree));
        assertEquals(pinned, pool.pinnedHeapMemory() + pool.pinnedDirectMemory());
    }

    @Test
    public void copiedTreeOwnsItsDataAfterReleasingTheTemporaryBuffer() {
        var pool = UnpooledByteBufAllocator.DEFAULT.metric();
        var tree = new DefaultMessageTree();
        var tx = new DefaultTransaction("URL", "/copy");
        tx.setTimestamp(1704067199999L);
        tx.setDurationInMicros(1234);
        tx.setStatus("0");
        String data = "订单\t\n\\".repeat(1000);
        tx.addData(data);
        tree.setMessage(tx);
        long before = pool.usedHeapMemory() + pool.usedDirectMemory();
        var copy = tree.copyForTest();
        assertNotSame(tx, copy.getMessage());
        assertEquals(tx.getTimestamp(), copy.getMessage().getTimestamp());
        assertEquals(data, copy.getMessage().getData().toString());
        assertEquals(before, pool.usedHeapMemory() + pool.usedDirectMemory());
    }

    @Test
    public void nativeStringsUseUtf8ByteLengthsAndJdkReplacementForInvalidInput() {
        var codec = new NativeMessageCodec();
        for (String text : List.of("", "a".repeat(127), "b".repeat(128), "订单🚀".repeat(2000),
                "\uD800中", "\uD800\uD800\uDC00", "\uDC00")) {
            var tree = new DefaultMessageTree();
            tree.setDomain(text);
            var tx = new DefaultTransaction("URL", "/test");
            tx.addChild(new DefaultEvent("Cache", "hit"));
            tree.setMessage(tx);
            ByteBuf frame = codec.encode(tree);
            try {
                assertEquals(frame.readableBytes() - 4, frame.getInt(0));
                byte[] utf8 = text.getBytes(StandardCharsets.UTF_8);
                int offset = 7; // Size prefix and NT1 version
                for (int n = utf8.length; n >= 128; n >>>= 7) {
                    assertEquals((n & 127) | 128, frame.getUnsignedByte(offset++));
                }
                assertEquals(utf8.length >>> (7 * (offset - 7)), frame.getUnsignedByte(offset++));
                byte[] actual = new byte[utf8.length];
                frame.getBytes(offset, actual);
                assertArrayEquals(utf8, actual);
                var decoded = codec.decode(frame);
                assertEquals(new String(utf8, StandardCharsets.UTF_8), decoded.getDomain());
                assertEquals("hit", ((DefaultTransaction) decoded.getMessage()).getChildren().getFirst().getName());
            } finally {
                frame.release();
            }
        }
    }
}
