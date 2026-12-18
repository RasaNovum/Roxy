package net.rasanovum.roxyhost;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.AbstractList;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class RoxyGsonBridge {
    private RoxyGsonBridge() {
    }

    public static Map<String, JsonElement> asMap(JsonObject object) {
        return new AbstractMap<>() {
            @Override
            public Set<Entry<String, JsonElement>> entrySet() {
                return object.entrySet();
            }

            @Override
            public JsonElement put(String key, JsonElement value) {
                Objects.requireNonNull(key);
                Objects.requireNonNull(value);
                JsonElement previous = object.get(key);
                object.add(key, value);
                return previous;
            }

            @Override
            public JsonElement remove(Object key) {
                return key instanceof String name ? object.remove(name) : null;
            }
        };
    }

    public static List<JsonElement> asList(JsonArray array) {
        return new AbstractList<>() {
            @Override
            public JsonElement get(int index) {
                return array.get(index);
            }

            @Override
            public int size() {
                return array.size();
            }

            @Override
            public JsonElement set(int index, JsonElement value) {
                return array.set(index, Objects.requireNonNull(value));
            }

            @Override
            public void add(int index, JsonElement value) {
                Objects.requireNonNull(value);
                if (index < 0 || index > size()) throw new IndexOutOfBoundsException(index);
                array.add(value);
                for (int i = size() - 1; i > index; i--) array.set(i, array.get(i - 1));
                array.set(index, value);
                modCount++;
            }

            @Override
            public JsonElement remove(int index) {
                JsonElement old = array.remove(index);
                modCount++;
                return old;
            }
        };
    }
}
