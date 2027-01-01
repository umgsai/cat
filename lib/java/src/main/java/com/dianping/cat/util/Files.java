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
package com.dianping.cat.util;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.dianping.cat.log.CatLogger;

public class Files {
    public static Dir forDir() {
        return Dir.INSTANCE;
    }

    public static IO forIO() {
        return IO.INSTANCE;
    }

    public static Zip forZip() {
        return Zip.INSTANCE;
    }

    public enum AutoClose {
        NONE,
        INPUT,
        OUTPUT,
        INPUT_OUTPUT;

        public void close(InputStream is) {
            if (this == INPUT || this == INPUT_OUTPUT) {
                if (is != null) {
                    try {
                        is.close();
                    } catch (IOException e) {
                        CatLogger.getInstance().warn("Failed to close a resource in AutoClose.", e);
                    }
                }
            }
        }

        public void close(OutputStream os) {
            if (this == OUTPUT || this == INPUT_OUTPUT) {
                if (os != null) {
                    try {
                        os.close();
                    } catch (IOException e) {
                        CatLogger.getInstance().warn("Failed to close a resource in AutoClose.", e);
                    }
                }
            }
        }
    }

    public enum Dir {
        INSTANCE;

        public void copyDir(File from, File to) throws IOException {
            copyDir(from, to, null);
        }

        public void copyDir(File from, File to, Policy policy) throws IOException {
            String[] names = from.list();

            createDir(to);

            if (names != null) {
                for (String name : names) {
                    File file = new File(from, name);

                    if (policy == null || policy.apply(file.getPath())) {
                        if (file.isDirectory()) {
                            copyDir(file, new File(to, name));
                        } else {
                            copyFile(file, new File(to, name));
                        }
                    }
                }
            }
        }

        public void copyFile(File from, File to) throws IOException {
            createDir(to.getParentFile());

            IO.INSTANCE.copy(new FileInputStream(from), new FileOutputStream(to), AutoClose.INPUT_OUTPUT);
            to.setLastModified(from.lastModified());
        }

        public void createDir(File dir) {
            if (!dir.exists()) {
                if (!dir.mkdirs()) {
                    throw new RuntimeException(String.format("Cant' create directory(%s)!", dir));
                }
            }
        }

        public boolean delete(File file) {
            return delete(file, false);
        }

        public boolean delete(File file, boolean recursive) {
            if (file.exists()) {
                if (file.isFile()) {
                    return file.delete();
                } else if (file.isDirectory()) {
                    if (recursive) {
                        File[] children = file.listFiles();

                        if (children != null) {
                            for (File child : children) {
                                delete(child, true);
                            }
                        }
                    }

                    return file.delete();
                }
            }

            return false;
        }
    }

    public enum IO {
        INSTANCE;

        public void copy(InputStream is, OutputStream os) throws IOException {
            copy(is, os, AutoClose.NONE);
        }

        public void copy(InputStream is, OutputStream os, AutoClose stream) throws IOException {
            try {
                is.transferTo(os);
            } finally {
                stream.close(is);
                stream.close(os);
            }
        }

        public byte[] readFrom(File file) throws IOException {
            return readFrom(new FileInputStream(file), (int) file.length());
        }

        public String readFrom(File file, String charsetName) throws IOException {
            return new String(readFrom(file), charsetName);
        }

        public byte[] readFrom(InputStream is) throws IOException {
            try {
                return is.readAllBytes();
            } finally {
                AutoClose.INPUT.close(is);
            }
        }

        public byte[] readFrom(InputStream is, int expectedSize) throws IOException {
            byte[] content = new byte[expectedSize];

            try {
                is.readNBytes(content, 0, expectedSize);
            } finally {
                AutoClose.INPUT.close(is);
            }

            return content;
        }

        public String readFrom(InputStream is, String charsetName) throws IOException {
            return new String(readFrom(is), charsetName);
        }

        public void writeTo(File file, byte[] data) throws IOException {
            if (file.isDirectory()) {
                throw new IOException(String.format("Can't write to an existing directory(%s)", file));
            }

            Dir.INSTANCE.createDir(file.getParentFile());

            FileOutputStream fos = new FileOutputStream(file);

            try {
                fos.write(data);
            } finally {
                try {
                    fos.close();
                } catch (IOException e) {
                    CatLogger.getInstance().warn("Failed to close a resource in IO.", e);
                }
            }
        }

        public void writeTo(File file, String data) throws IOException {
            writeTo(file, data, "utf-8");
        }

        public void writeTo(File file, String data, String charsetName) throws IOException {
            writeTo(file, data.getBytes(charsetName));
        }
    }

    public interface Policy {
        boolean apply(String path);
    }

    public enum Zip {
        INSTANCE;

        public List<String> copyDir(ZipInputStream zis, File baseDir) throws IOException {
            return copyDir(zis, baseDir, null);
        }

        public List<String> copyDir(ZipInputStream zis, File baseDir, Policy policy) throws IOException {
            List<String> entryNames = new ArrayList<String>();

            if (!baseDir.exists()) {
                Dir.INSTANCE.createDir(baseDir);
            }

            while (true) {
                ZipEntry entry = zis.getNextEntry();

                if (entry == null) {
                    break;
                }

                if (policy == null || policy.apply(entry.getName())) {
                    if (entry.isDirectory()) {
                        Dir.INSTANCE.createDir(new File(baseDir, entry.getName()));
                    } else {
                        File target = new File(baseDir, entry.getName());

                        target.getParentFile().mkdirs();
                        IO.INSTANCE.copy(zis, new FileOutputStream(target), AutoClose.OUTPUT);
                    }
                }
            }

            return entryNames;
        }
    }
}
