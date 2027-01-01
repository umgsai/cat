/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.message.codec;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Stack;

import io.netty.buffer.ByteBuf;

import com.dianping.cat.message.Event;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageTree;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class WaterfallMessageCodec {

	public static final String ID = "waterfall";

	private static final String VERSION = "WF2"; // Waterfall version 2

	private BufferWriter writer = new HtmlEncodingBufferWriter();

	private BufferHelper bufferHelper = new BufferHelper(writer);

	private String[] colors = { "#0066ff", "#006699", "#006633", "#0033ff", "#003399", "#003333" };

	protected int calculateLines(Transaction t) {
		int count = 1;

		for (Message child : t.getChildren()) {
			if (child instanceof Transaction) {
				count += calculateLines((Transaction) child);
			} else if (child instanceof Event) {
				if (child.getType().equals("RemoteCall")) {
					count++;
				}
			}
		}

		return count;
	}

	public void encode(MessageTree tree, ByteBuf buf) {
		Message message = tree.getMessage();

		if (message instanceof Transaction) {
			int count = 0;
			int index = buf.writerIndex();
			BufferHelper helper = bufferHelper;
			Transaction t = (Transaction) message;
			Locator locator = new Locator();
			Ruler ruler = new Ruler((int) t.getDurationInMicros());

			ruler.setWidth(1400);
			ruler.setHeight(18 * calculateLines(t) + 10);
			ruler.setOffsetX(200);
			ruler.setOffsetY(10);

			buf.writeInt(0); // place-holder

			count += helper.table1(buf);
			count += helper.crlf(buf);
			count += encodeHeader(tree, buf, ruler);

			count += encodeRuler(buf, locator, ruler);
			count += encodeTransaction(tree, t, buf, locator, ruler);

			count += encodeFooter(tree, buf);
			count += helper.table2(buf);
			buf.setInt(index, count);
		}
	}

	protected int encodeFooter(MessageTree tree, ByteBuf buf) {
		BufferHelper helper = bufferHelper;
		XmlBuilder b = new XmlBuilder();
		StringBuilder sb = b.getResult();

		b.tag2("g");
		b.tag2("svg");
		sb.append("</td></tr>");

		return helper.write(buf, sb.toString());
	}

	protected int encodeHeader(MessageTree tree, ByteBuf buf, Ruler ruler) {
		BufferHelper helper = bufferHelper;
		XmlBuilder b = new XmlBuilder();
		StringBuilder sb = b.getResult();

		sb.append("<tr class=\"header\"><td>");
		sb.append(VERSION).append(" ").append(tree.getDomain()).append(" ");
		sb.append(tree.getHostName()).append(" ").append(tree.getIpAddress()).append(" ");
		sb.append(tree.getThreadGroupName()).append(" ").append(tree.getThreadId()).append(" ");
		sb.append(tree.getThreadName()).append(" ").append(tree.getMessageId()).append(" ");
		sb.append(tree.getParentMessageId()).append(" ").append(tree.getRootMessageId()).append(" ");
		sb.append(tree.getSessionToken()).append(" ");
		sb.append("</td></tr>");
		sb.append("<tr><td>");

		int height = ruler.getHeight();
		int width = ruler.getWidth();

		b.add("<!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\">\r\n");
		b.tag1("svg", "x", 0, "y", 0, "width", width, "height", height, "viewBox", "0,0," + width + "," + height, "xmlns",
								"http://www.w3.org/2000/svg", "version", "1.1");
		b.tag1("g", "font-size", "12", "stroke", "gray");

		return helper.write(buf, sb.toString());
	}

	protected int encodeRemoteCall(MessageTree tree, Event event, ByteBuf buf, Locator locator, Ruler ruler) {
		int count = 0;

		locator.downLevel(true);
		locator.nextLine();
		count += encodeRemoteCallLine(tree, event, buf, locator, ruler);
		locator.upLevel();

		return count;
	}

	protected int encodeRemoteCallLine(MessageTree tree, Event event, ByteBuf buf, Locator locator, Ruler ruler) {
		BufferHelper helper = bufferHelper;
		XmlBuilder b = new XmlBuilder();
		StringBuilder sb = b.getResult();
		int width = 6;
		int height = 18;
		int x = 0;
		int y = locator.getLine() * height + ruler.getOffsetY();
		String logviewId = String.valueOf(event.getData());

		b.branch(locator, x, y, width, height);
		x += locator.getLevel() * width;
		b.tagWithText("text", "<a href='#'>[:: show ::]</a>", "x", x + 2, "y", y - 5, "font-size", "16", "stroke-width", "0",
								"fill", "blue", "onclick", "popup('" + logviewId + "');");

		return helper.write(buf, sb.toString());
	}

	protected int encodeRuler(ByteBuf buf, Locator locator, Ruler ruler) {
		BufferHelper helper = bufferHelper;
		XmlBuilder b = new XmlBuilder();
		StringBuilder sb = b.getResult();
		PathBuilder p = new PathBuilder();
		int height = ruler.getHeight();

		b.tag1("g", "id", "ruler", "font-size", "12", "text-anchor", "middle", "stroke", "black", "stroke-width", "1");

		int unitNum = ruler.getUnitNum();
		int unitStep = ruler.getUnitStep();
		int unit = (int) ruler.getUnit();
		int x = ruler.getOffsetX();
		int y = 10;

		for (int i = 0; i <= unitNum; i++) {
			String text;

			if (unitStep >= 1000) {
				text = (i * unitStep / 1000) + "ms";
			} else {
				text = (i * unitStep) + "us";
			}

			b.tagWithText("text", text, "x", x + i * unit, "y", y, "stroke-width", "0");
		}

		for (int i = 0; i <= unitNum; i++) {
			b.tag("path", "d", p.moveTo(x + i * unit, y + 6).v(height).build(), "stroke-dasharray", "3,4");
		}

		b.tag2("g");

		return helper.write(buf, sb.toString());
	}

	protected int encodeTransaction(MessageTree tree, Transaction transaction, ByteBuf buf, Locator locator, Ruler ruler) {
		List<Message> children = getVisibleChildren(transaction);
		int count = 0;

		locator.downLevel(children.isEmpty());
		locator.nextLine();
		count += encodeTransactionLine(tree, transaction, buf, locator, ruler);

		int len = children.size();

		for (int i = 0; i < len; i++) {
			Message child = children.get(i);

			locator.setLast(i == len - 1);

			if (child instanceof Transaction) {
				count += encodeTransaction(tree, (Transaction) child, buf, locator, ruler);
			} else if (child instanceof Event && "RemoteCall".equals(child.getType())) {
				count += encodeRemoteCall(tree, (Event) child, buf, locator, ruler);
			}
		}

		locator.upLevel();
		return count;
	}

	protected int encodeTransactionLine(MessageTree tree, Transaction t, ByteBuf buf, Locator locator, Ruler ruler) {
		BufferHelper helper = bufferHelper;
		XmlBuilder b = new XmlBuilder();
		int width = 6;
		int height = 18;
		int x = 0;
		int y = locator.getLine() * height + ruler.getOffsetY();
		String tid = "t" + locator.getLine();
		long t0 = tree.getMessage().getTimestamp();
		long t1 = t.getTimestamp();
		int rx = ruler.calcX((t1 - t0) * 1000);
		int rw = ruler.calcWidth(t.getDurationInMicros() * 1000);
		int[] segments = getTransactionDurationSegments(t);

		b.branch(locator, x, y, width, height);
		x += locator.getLevel() * width;

		if (t.getStatus().equals("0")) {
			b.tag1("text", "x", x, "y", y - 5, "font-weight", "bold", "stroke-width", "0");
		} else {
			b.tag1("text", "x", x, "y", y - 5, "font-weight", "bold", "stroke-width", "0", "fill", "red");
		}

		b.add(t.getType()).newLine();
		b.tag("set", "attributeName", "fill", "to", "red", "begin", tid + ".mouseover", "end", tid + ".mouseout");
		b.tag2("text");

		if (segments == null) {
			String durationInMillis = String.format("%.2f %s", t.getDurationInMicros() / 1000.0, t.getName());

			b.tag("rect", "x", rx + 1, "y", y - 15, "width", rw, "height", height - 2, "fill", "#0066ff", "opacity", "0.5");
			b.tagWithText("text", durationInMillis, "x", rx + 5, "y", y - 3, "font-size", "11", "stroke-width", "0");
		} else {
			int index = 0;

			for (int segment : segments) {
				int w = ruler.calcWidth(segment);
				String durationInMillis = String.format("%.2f %s", segment / 1000.0 / 1000.0, index == 0 ? t.getName() : "");
				String color = colors[index % colors.length];

				b.tag("rect", "x", rx + 1, "y", y - 15, "width", w, "height", height - 2, "fill", color, "opacity", "0.5");
				b.tagWithText("text", durationInMillis, "x", rx + 5, "y", y - 3, "font-size", "11", "stroke-width", "0");

				index++;
				rx += w;
			}
		}

		b.tag("rect", "id", tid, "x", ruler.getOffsetX() + 1, "y", y - 15, "width", ruler.getWidth(), "height", height,
								"fill", "#ffffff", "stroke-width", "0", "opacity", "0.01");

		return helper.write(buf, b.getResult().toString());
	}

	private int[] getTransactionDurationSegments(Transaction t) {
		String data = t.getData().toString();

		if (data.startsWith("_m=")) {
			int pos = data.indexOf('&');
			String str;

			if (pos < 0) {
				str = data.substring(3);
			} else {
				str = data.substring(3, pos);
			}

			List<String> parts = Arrays.asList(str.split(","));
			int len = parts.size();
			int[] segments = new int[len];

			for (int i = 0; i < len; i++) {
				String part = parts.get(i);

				try {
					segments[i] = Integer.parseInt(part) * 1000;
				} catch (Exception e) {
					log.warn("WaterfallMessageCodec.getTransactionDurationSegments failed.", e);
				}
			}

			return segments;
		} else if (data.startsWith("_u=")) {
			int pos = data.indexOf('&');
			String str;

			if (pos < 0) {
				str = data.substring(3);
			} else {
				str = data.substring(3, pos);
			}

			List<String> parts = Arrays.asList(str.split(","));
			int len = parts.size();
			int[] segments = new int[len];

			for (int i = 0; i < len; i++) {
				String part = parts.get(i);

				try {
					segments[i] = Integer.parseInt(part);
				} catch (Exception e) {
					log.warn("WaterfallMessageCodec.getTransactionDurationSegments failed.", e);
				}
			}

			return segments;
		} else {
			return null;
		}
	}

	protected List<Message> getVisibleChildren(Transaction parent) {
		List<Message> children = new ArrayList<Message>();

		for (Message child : parent.getChildren()) {
			if (child instanceof Transaction) {
				children.add(child);
			} else if (child instanceof Event && "RemoteCall".equals(child.getType())) {
				children.add(child);
			}
		}

		return children;
	}

	public void setBufferWriter(BufferWriter writer) {
		this.writer = writer;
		bufferHelper = new BufferHelper(this.writer);
	}

	protected static class BufferHelper {
		private static final byte[] TABLE1 = "<table class=\"logview\">".getBytes();

		private static final byte[] TABLE2 = "</table>".getBytes();

		private static final byte[] TR1 = "<tr>".getBytes();

		private static final byte[] TR2 = "</tr>".getBytes();

		private static final byte[] TD1 = "<td>".getBytes();

		private static final byte[] TD2 = "</td>".getBytes();

		private static final byte[] NBSP = "&nbsp;".getBytes();

		private static final byte[] CRLF = "\r\n".getBytes();

		private BufferWriter writer;

		public BufferHelper(BufferWriter writer) {
			this.writer = writer;
		}

		public int crlf(ByteBuf buf) {
			buf.writeBytes(CRLF);
			return CRLF.length;
		}

		public int nbsp(ByteBuf buf, int count) {
			for (int i = 0; i < count; i++) {
				buf.writeBytes(NBSP);
			}

			return count * NBSP.length;
		}

		public int table1(ByteBuf buf) {
			buf.writeBytes(TABLE1);
			return TABLE1.length;
		}

		public int table2(ByteBuf buf) {
			buf.writeBytes(TABLE2);
			return TABLE2.length;
		}

		public int td(ByteBuf buf, String str) {
			return td(buf, str, null);
		}

		public int td(ByteBuf buf, String str, String attributes) {
			if (str == null) {
				str = "null";
			}

			byte[] data = str.getBytes();
			int count = 0;

			if (attributes == null) {
				buf.writeBytes(TD1);
				count += TD1.length;
			} else {
				String tag = "<td " + attributes + ">";
				byte[] bytes = tag.getBytes();

				buf.writeBytes(bytes);
				count += bytes.length;
			}

			buf.writeBytes(data);
			count += data.length;

			buf.writeBytes(TD2);
			count += TD2.length;

			return count;
		}

		public int td1(ByteBuf buf) {
			buf.writeBytes(TD1);
			return TD1.length;
		}

		public int td1(ByteBuf buf, String attributes) {
			if (attributes == null) {
				buf.writeBytes(TD1);
				return TD1.length;
			} else {
				String tag = "<td " + attributes + ">";
				byte[] bytes = tag.getBytes();

				buf.writeBytes(bytes);
				return bytes.length;
			}
		}

		public int td2(ByteBuf buf) {
			buf.writeBytes(TD2);
			return TD2.length;
		}

		public int tr1(ByteBuf buf, String styleClass) {
			if (styleClass == null) {
				buf.writeBytes(TR1);
				return TR1.length;
			} else {
				String tag = "<tr class=\"" + styleClass + "\">";
				byte[] bytes = tag.getBytes();

				buf.writeBytes(bytes);
				return bytes.length;
			}
		}

		public int tr2(ByteBuf buf) {
			buf.writeBytes(TR2);
			return TR2.length;
		}

		public int write(ByteBuf buf, byte b) {
			buf.writeByte(b);
			return 1;
		}

		public int write(ByteBuf buf, String str) {
			if (str == null) {
				str = "null";
			}

			byte[] data = str.getBytes();

			buf.writeBytes(data);
			return data.length;
		}

		public int writeRaw(ByteBuf buf, String str) {
			if (str == null) {
				str = "null";
			}

			byte[] data;

			try {
				data = str.getBytes("utf-8");
			} catch (UnsupportedEncodingException e) {
				log.warn("BufferHelper.writeRaw failed.", e);
				data = str.getBytes();
			}

			return writer.writeTo(buf, data);
		}
	}

	protected static class Locator {
		private int level;

		private int line;

		private Stack<Boolean> last = new Stack<Boolean>();

		private Stack<Integer> flags = new Stack<Integer>();

		public void downLevel(boolean atomic) {
			if (level > 0) {
				boolean last = this.last.peek();

				flags.pop();

				if (last) {
					flags.push(6); // 00110
				} else {
					flags.push(22); // 10110
				}

				for (int i = 0; i < level - 1; i++) {
					Integer flag = flags.get(i);
					int f = flag;

					if (flag == 6) { // 00110
						f = 0; // 00000
					} else if (flag == 22) { // 10110
						f = 20; // 10100
					}

					flags.set(i, f);
				}
			}

			boolean root = level == 0;

			if (atomic) {
				if (root) {
					flags.push(1); // 00001
				} else {
					flags.push(9); // 01001
				}
			} else {
				if (root) {
					flags.push(17); // 10001
				} else {
					flags.push(25); // 11001
				}
			}

			this.last.push(root ? true : false);
			level++;
		}

		public Stack<Integer> getFlags() {
			return flags;
		}

		public boolean getLast(int level) {
			return last.get(level);
		}

		public int getLevel() {
			return level;
		}

		public int getLine() {
			return line;
		}

		public boolean isFirst() {
			return level == 1;
		}

		public boolean isLast() {
			return last.peek();
		}

		public void setLast(boolean last) {
			this.last.pop();
			this.last.push(last);
		}

		public void nextLine() {
			line++;
		}

		@Override
		public String toString() {
			return String.format("Locator[level=%s, line=%s, first=%s, last=%s]", level, line, isFirst(), isLast());
		}

		public void upLevel() {
			level--;
			last.pop();
			flags.pop();
		}
	}

	protected static class PathBuilder {
		private int marker;

		private StringBuilder sb = new StringBuilder(64);

		public String build() {
			String result = sb.toString();

			sb.setLength(0);
			return result;
		}

		public PathBuilder h(int deltaX) {
			sb.append(" h").append(deltaX);
			return this;
		}

		public PathBuilder m(int deltaX, int deltaY) {
			sb.append(" m").append(deltaX).append(',').append(deltaY);
			return this;
		}

		public PathBuilder mark() {
			marker = sb.length();
			return this;
		}

		public PathBuilder moveTo(int x, int y) {
			sb.append('M').append(x).append(',').append(y);
			return this;
		}

		public PathBuilder repeat(int count) {
			int pos = sb.length();

			for (int i = 0; i < count; i++) {
				sb.append(sb.subSequence(marker, pos));
			}

			return this;
		}

		public PathBuilder v(int deltaY) {
			sb.append(" v").append(deltaY);
			return this;
		}
	}

	protected static class Ruler {
		private static final int[] UNITS = { 1, 2, 3, 5 };

		@Setter
		public int width;

		private int maxValue;

		private int unitNum;

		private int unitStep;

		@Setter
		private int height;

		@Setter
		private int offsetX;

		@Setter
		private int offsetY;

		public Ruler(int maxValue) {
			this.maxValue = maxValue;

			int e = 1;
			int value = maxValue;

			while (true) {
				if (value > 50) {
					value = (value + 9) / 10;
					e *= 10;
				} else {
					if (value < 6) {
						unitNum = value;
						unitStep = e;
					} else {
						for (int unit : UNITS) {
							int num = (value + unit - 1) / unit;

							if (num >= 6 && num <= 10) {
								unitNum = num;
								unitStep = unit * e;
								break;
							}
						}
					}

					break;
				}
			}
		}

		public int calcWidth(long timeInMicros) {
			int w = (int) (timeInMicros * getUnit() / unitStep / 1000);

			if (w == 0 && timeInMicros > 0) {
				w = 1;
			}

			return w;
		}

		public int calcX(long timeInMillis) {
			int w = (int) (timeInMillis * getUnit() / unitStep);

			if (w == 0 && timeInMillis > 0) {
				w = 1;
			}

			return w + offsetX;
		}

		public int getHeight() {
			return height;
		}

		public int getMaxValue() {
			return maxValue;
		}

		public int getOffsetX() {
			return offsetX;
		}

		public int getOffsetY() {
			return offsetY;
		}

		public double getUnit() {
			return (width - offsetX - 20) * 1.0 / unitNum;
		}

		public int getUnitNum() {
			return unitNum;
		}

		public int getUnitStep() {
			return unitStep;
		}

		public int getWidth() {
			return width;
		}

		@Override
		public String toString() {
			return String.format("[%s, %s, %s]", maxValue, unitNum, unitStep);
		}
	}

	protected static class XmlBuilder {
		private boolean compact;

		private int level;

		private StringBuilder sb = new StringBuilder(8192);

		public XmlBuilder add(String text) {
			sb.append(text);
			return this;
		}

		public void branch(Locator locator, int x, int y, int width, int height) {
			PathBuilder p = new PathBuilder();
			int w = width / 2;
			int h = height / 2;
			int r = 2;

			for (Integer flag : locator.getFlags()) {
				int cx = x + w;
				int cy = y - h;

				if ((flag & 2) != 0) { // 00010
					tag("path", "d", p.moveTo(cx, cy).h(w).build());
				}

				if ((flag & 4) != 0) { // 00100
					tag("path", "d", p.moveTo(cx, cy).v(-h).build());
				}

				if ((flag & 8) != 0) { // 01000
					tag("path", "d", p.moveTo(cx, cy).h(-w).build());
				}

				if ((flag & 16) != 0) { // 10000
					tag("path", "d", p.moveTo(cx, cy).v(h).build());
				}

				if ((flag & 1) != 0) { // 00001
					sb.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy).append("\" r=\"").append(r)
											.append("\" stroke=\"red\" fill=\"white\"/>");
				}

				x += width;
			}
		}

		public XmlBuilder element(String name, String value) {
			indent();
			sb.append('<').append(name).append('>');
			sb.append(value);
			sb.append("</").append(name).append(">");
			newLine();
			return this;
		}

		public StringBuilder getResult() {
			return sb;
		}

		public XmlBuilder indent() {
			if (!compact) {
				for (int i = level - 1; i >= 0; i--) {
					sb.append("  ");
				}
			}

			return this;
		}

		public XmlBuilder newLine() {
			sb.append("\r\n");
			return this;
		}

		public XmlBuilder tag(String name, Object... attributes) {
			return tagWithText(name, null, attributes);
		}

		public XmlBuilder tag1(String name, Object... attributes) {
			indent();

			sb.append('<').append(name);

			int len = attributes.length;
			for (int i = 0; i < len; i += 2) {
				Object key = attributes[i];
				Object val = attributes[i + 1];

				if (val != null) {
					sb.append(' ').append(key).append("=\"").append(val).append('"');
				}
			}

			sb.append(">");
			newLine();
			level++;
			return this;
		}

		public XmlBuilder tag2(String name) {
			level--;
			indent();
			sb.append("</").append(name).append(">");
			newLine();
			return this;
		}

		public XmlBuilder tagWithText(String name, Object text, Object... attributes) {
			indent();

			sb.append('<').append(name);

			int len = attributes.length;
			for (int i = 0; i < len; i += 2) {
				Object key = attributes[i];
				Object val = attributes[i + 1];

				if (val != null) {
					sb.append(' ').append(key).append("=\"").append(val).append('"');
				}
			}

			if (text == null) {
				sb.append("/>");
			} else {
				sb.append('>').append(text).append("</").append(name).append('>');
			}

			newLine();
			return this;
		}
	}
}
