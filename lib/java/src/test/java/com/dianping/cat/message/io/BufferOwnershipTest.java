package com.dianping.cat.message.io;

import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.codec.NativeMessageCodec;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.RejectedExecutionException;

import static org.junit.Assert.*;

public class BufferOwnershipTest {
    @BeforeClass
    public static void initialize() {
        Cat.initializeByDomainForce("cat");
    }

    private ByteBuf encode() {
        Transaction transaction = Cat.newTransaction("URL", "/buffer");
        try {
            transaction.setStatus(Transaction.SUCCESS);
            return new NativeMessageCodec().encode(Cat.getManager().getThreadLocalMessageTree());
        } finally {
            transaction.complete();
        }
    }

    @Test
    public void writtenFrameIsReleasedByTheChannel() {
        EmbeddedChannel channel = new EmbeddedChannel();
        ByteBuf frame = encode();
        try {
            TcpSocketSender.writeFrame(channel, frame);
            assertEquals(1, frame.refCnt());
            assertSame(frame, channel.outboundMessages().peek());
        } finally {
            channel.finishAndReleaseAll();
        }
        assertEquals(0, frame.refCnt());
    }

    @Test
    public void closedChannelReleasesFailedWrite() {
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.finishAndReleaseAll();
        ByteBuf frame = encode();
        TcpSocketSender.writeFrame(channel, frame);
        assertEquals(0, frame.refCnt());
    }

    @Test
    public void synchronousRejectionReleasesUnacceptedFrame() {
        EmbeddedChannel channel = new EmbeddedChannel() {
            @Override
            public io.netty.channel.ChannelFuture writeAndFlush(Object message) {
                throw new RejectedExecutionException();
            }
        };
        try {
            ByteBuf frame = encode();
            assertThrows(RejectedExecutionException.class, () -> TcpSocketSender.writeFrame(channel, frame));
            assertEquals(0, frame.refCnt());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
