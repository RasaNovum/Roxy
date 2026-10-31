package net.rasanovum.roxyfabric.loader.api;

import net.rasanovum.roxyfabric.loader.api.metadata.ModMetadata;

import java.nio.file.Path;
import java.util.List;

public interface ModContainer {
    ModMetadata getMetadata();
    List<Path> getRootPaths();
}

