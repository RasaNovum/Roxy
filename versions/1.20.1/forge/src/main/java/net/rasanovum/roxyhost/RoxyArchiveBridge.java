package net.rasanovum.roxyhost;

import org.apache.commons.compress.archivers.zip.ZipFile;

import java.io.File;
import java.io.IOException;

public final class RoxyArchiveBridge {
    private RoxyArchiveBridge() {
    }

    public static ZipFile open(File file) throws IOException {
        return new ZipFile(file);
    }
}
