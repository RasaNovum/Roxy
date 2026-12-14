package net.rasanovum.roxy.fabric;

import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.Person;
import net.rasanovum.roxy.core.RoxyVoxyLocator;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RoxyVoxyModContainer implements ModContainer {
    private final Path patchedJar;
    private final ModMetadata metadata;
    private final ModOrigin origin;
    private volatile FileSystem zipFileSystem;
    private volatile List<Path> rootPaths;

    public RoxyVoxyModContainer(Path patchedJar, RoxyVoxyLocator.VoxyModDescriptor descriptor) {
        this.patchedJar = patchedJar.toAbsolutePath().normalize();
        this.metadata = new DescriptorMetadata(descriptor);
        this.origin = new PathOrigin(this.patchedJar);
    }

    @Override
    public ModMetadata getMetadata() {
        return metadata;
    }

    @Override
    public List<Path> getRootPaths() {
        List<Path> current = rootPaths;
        if (current != null && zipFileSystem != null && zipFileSystem.isOpen()) {
            return current;
        }
        synchronized (this) {
            if (rootPaths != null && zipFileSystem != null && zipFileSystem.isOpen()) {
                return rootPaths;
            }
            try {
                FileSystem fs = FileSystems.newFileSystem(patchedJar, (ClassLoader) null);
                zipFileSystem = fs;
                List<Path> roots = new java.util.ArrayList<>();
                for (Path root : fs.getRootDirectories()) {
                    roots.add(root);
                }
                rootPaths = List.copyOf(roots);
                return rootPaths;
            } catch (IOException exception) {
                throw new IllegalStateException("Roxy could not mount patched Voxy jar filesystem: " + patchedJar, exception);
            }
        }
    }

    @Override
    public ModOrigin getOrigin() {
        return origin;
    }

    @Override
    public Optional<ModContainer> getContainingMod() {
        return Optional.empty();
    }

    @Override
    public Collection<ModContainer> getContainedMods() {
        return List.of();
    }

    @Override
    @Deprecated
    public Path getRootPath() {
        return getRootPaths().get(0);
    }

    @Override
    @Deprecated
    public Path getPath(String file) {
        return getRootPath().resolve(file);
    }

    private static final class PathOrigin implements ModOrigin {
        private final List<Path> paths;

        private PathOrigin(Path path) {
            this.paths = List.of(path);
        }

        @Override
        public Kind getKind() {
            return Kind.PATH;
        }

        @Override
        public List<Path> getPaths() {
            return paths;
        }

        @Override
        public String getParentModId() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getParentSubLocation() {
            throw new UnsupportedOperationException();
        }
    }

    private static final class DescriptorMetadata implements ModMetadata {
        private final RoxyVoxyLocator.VoxyModDescriptor descriptor;
        private final Version version;
        private final List<Person> authors;
        private final Map<String, CustomValue> customValues;

        private DescriptorMetadata(RoxyVoxyLocator.VoxyModDescriptor descriptor) {
            this.descriptor = descriptor;
            this.version = parseVersion(descriptor.version());
            this.authors = descriptor.authors().stream()
                    .<Person>map(SimplePerson::new)
                    .toList();
            String commit = descriptor.commit();
            this.customValues = commit == null || commit.isBlank()
                    ? Map.of()
                    : Map.of("commit", new StringCustomValue(commit));
        }

        private static Version parseVersion(String raw) {
            try {
                return Version.parse(raw);
            } catch (VersionParsingException ignored) {
                return new FallbackVersion(raw);
            }
        }

        @Override
        public String getType() {
            return "fabric";
        }

        @Override
        public String getId() {
            return descriptor.id();
        }

        @Override
        public Collection<String> getProvides() {
            return List.of();
        }

        @Override
        public Version getVersion() {
            return version;
        }

        @Override
        public ModEnvironment getEnvironment() {
            return ModEnvironment.UNIVERSAL;
        }

        @Override
        public Collection<ModDependency> getDependencies() {
            return List.of();
        }

        @Override
        public String getName() {
            return descriptor.name();
        }

        @Override
        public String getDescription() {
            return descriptor.description();
        }

        @Override
        public Collection<Person> getAuthors() {
            return authors;
        }

        @Override
        public Collection<Person> getContributors() {
            return List.of();
        }

        @Override
        public ContactInformation getContact() {
            return ContactInformation.EMPTY;
        }

        @Override
        public Collection<String> getLicense() {
            String license = descriptor.license();
            return license == null || license.isBlank() ? List.of() : List.of(license);
        }

        @Override
        public Optional<String> getIconPath(int size) {
            return Optional.ofNullable(descriptor.icon());
        }

        @Override
        public boolean containsCustomValue(String key) {
            return customValues.containsKey(key);
        }

        @Override
        public CustomValue getCustomValue(String key) {
            return customValues.get(key);
        }

        @Override
        public Map<String, CustomValue> getCustomValues() {
            return customValues;
        }

        @Override
        @Deprecated
        public boolean containsCustomElement(String key) {
            return containsCustomValue(key);
        }
    }

    private record SimplePerson(String name) implements Person {
        @Override
        public String getName() {
            return name;
        }

        @Override
        public ContactInformation getContact() {
            return ContactInformation.EMPTY;
        }
    }

    private record FallbackVersion(String value) implements Version {
        @Override
        public String getFriendlyString() {
            return value;
        }

        @Override
        public int compareTo(Version o) {
            return value.compareTo(o.getFriendlyString());
        }
    }

    private record StringCustomValue(String value) implements CustomValue {
        @Override
        public CvType getType() {
            return CvType.STRING;
        }

        @Override
        public CvObject getAsObject() {
            throw new ClassCastException();
        }

        @Override
        public CvArray getAsArray() {
            throw new ClassCastException();
        }

        @Override
        public String getAsString() {
            return value;
        }

        @Override
        public Number getAsNumber() {
            throw new ClassCastException();
        }

        @Override
        public boolean getAsBoolean() {
            throw new ClassCastException();
        }
    }
}
