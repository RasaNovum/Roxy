package net.rasanovum.roxyfabric.loader.api.metadata;

import net.rasanovum.roxyfabric.loader.api.Version;

public interface ModMetadata {
    Version getVersion();
    CustomValue getCustomValue(String key);
}

