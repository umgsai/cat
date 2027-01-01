package com.dianping.cat.hadoop.hdfs.bucket;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.RawLocalFileSystem;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.xerial.snappy.SnappyOutputStream;

import com.dianping.cat.hadoop.hdfs.FileSystemManager;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.storage.MessageBlock;
import com.dianping.cat.message.storage.MessageBlockWriter;

public class HdfsMessageBucketTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	@Test
	public void readsIndexedTraceThroughConfiguredFileSystem() throws IOException {
		String messageId = "shop-7f000001-482155-7";
		File file = folder.newFile("orders");
		writeTrace(file, messageId);

		try (RawLocalFileSystem fs = new RawLocalFileSystem()) {
			fs.initialize(fs.getUri(), new Configuration(false));
			HdfsMessageBucket bucket = new HdfsMessageBucket();
			bucket.setId("archive");
			bucket.setFileSystemManager(new FileSystemManager() {
				@Override
				public FileSystem getFileSystem(String id, StringBuilder basePath) {
					Assert.assertEquals("archive", id);
					basePath.append(folder.getRoot().toURI());
					return fs;
				}
			});
			bucket.initialize(file.getName());
			try {
				Assert.assertNull(bucket.findById("shop-7f000001-482155-8"));
				Assert.assertEquals(0L, bucket.getLastAccessTime());
				MessageTree trace = bucket.findById(messageId);
				Assert.assertEquals(messageId, trace.getMessageId());
				Assert.assertEquals("findOrder", trace.getMessage().getName());
				Assert.assertTrue(bucket.getLastAccessTime() > 0);
			} finally {
				bucket.close();
			}
		}
	}

	private void writeTrace(File file, String messageId) throws IOException {
		String header = "PT1\tshop\tnode\t127.0.0.1\tmain\t42\tworker\t" + messageId + "\tparent\troot\t\n";
		String event = "E2025-01-02 03:04:05.006\tSQL\tfindOrder\t0\t\t\n";
		byte[] payload = (header + event).getBytes(StandardCharsets.UTF_8);
		ByteArrayOutputStream compressed = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new SnappyOutputStream(compressed))) {
			out.writeInt(payload.length);
			out.write(payload);
		}
		MessageBlock block = new MessageBlock(file.getName());
		block.addIndex(7, Integer.BYTES + payload.length);
		block.setData(compressed.toByteArray());
		MessageBlockWriter writer = new MessageBlockWriter(file);
		try {
			writer.writeBlock(block);
		} finally {
			writer.close();
		}
	}
}
