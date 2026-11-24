package net.rasanovum.roxy.core;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class RoxyMappingsTest {
    private static final String SAMPLE_MAP = String.join("\n",
            "C\tnet/minecraft/class_1937\tnet/minecraft/world/level/Level",
            "C\tnet/minecraft/class_638\tnet/minecraft/client/multiplayer/ClientLevel",
            "C\tnet/minecraft/class_2338\tnet/minecraft/core/BlockPos",
            "C\tnet/minecraft/class_2680\tnet/minecraft/world/level/block/state/BlockState",
            "C\tnet/minecraft/class_2561\tnet/minecraft/network/chat/Component",
            "C\tnet/minecraft/class_2960\tnet/minecraft/resources/ResourceLocation",
            "F\tnet/minecraft/class_1937\tfield_9236\tZ\tisClientSide",
            "M\tnet/minecraft/class_1937\tmethod_8320\t(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;\tgetBlockState"
    );

    private static RoxyMappings sample() throws Exception {
        Map<String, List<String>> hierarchy = Map.of(
                "net/minecraft/client/multiplayer/ClientLevel",
                List.of("net/minecraft/world/level/Level")
        );
        return RoxyMappings.parseRuntimeMap(
                new ByteArrayInputStream(SAMPLE_MAP.getBytes(StandardCharsets.UTF_8)),
                hierarchy
        );
    }

    @Test
    void mapsForwardAndReverseWithHierarchy() throws Exception {
        RoxyMappings toMojmap = sample();
        RoxyMappings toIntermediary = toMojmap.toIntermediary();

        assertEquals("net/minecraft/client/multiplayer/ClientLevel", toMojmap.mapClass("net/minecraft/class_638"));
        assertEquals("net/minecraft/class_638", toIntermediary.mapClass("net/minecraft/client/multiplayer/ClientLevel"));

        assertEquals(
                "getBlockState",
                toMojmap.mapMethodName(
                        "net/minecraft/class_638",
                        "method_8320",
                        "(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;"
                )
        );
        assertEquals(
                "method_8320",
                toIntermediary.mapMethodName(
                        "net/minecraft/client/multiplayer/ClientLevel",
                        "getBlockState",
                        "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
                )
        );
        assertEquals(
                "isClientSide",
                toMojmap.mapFieldName("net/minecraft/class_638", "field_9236", "Z")
        );
        assertEquals(
                "field_9236",
                toIntermediary.mapFieldName("net/minecraft/client/multiplayer/ClientLevel", "isClientSide", "Z")
        );
    }

    @Test
    void mapsAllMemberReferenceFormatsIncludingOwnerlessDescriptors() throws Exception {
        RoxyMappings toMojmap = sample();
        RoxyMappings toIntermediary = toMojmap.toIntermediary();

        assertEquals(
                "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                toMojmap.mapMemberReference(
                        "method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",
                        "net/minecraft/class_638"
                )
        );
        assertEquals(
                "method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",
                toIntermediary.mapMemberReference(
                        "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                        "net/minecraft/client/multiplayer/ClientLevel"
                )
        );
        assertEquals(
                "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                toMojmap.mapMemberReference(
                        "Lnet/minecraft/class_638;method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",
                        null
                )
        );
        assertEquals(
                "net.minecraft.client.multiplayer.ClientLevel.getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                toMojmap.mapMemberReference(
                        "net.minecraft.class_638.method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",
                        null
                )
        );
        assertEquals(
                "isClientSide:Z",
                toMojmap.mapMemberReference("field_9236:Z", "net/minecraft/class_638")
        );
        assertEquals(
                "field_9236:Z",
                toIntermediary.mapMemberReference("isClientSide:Z", "net/minecraft/client/multiplayer/ClientLevel")
        );
    }
}
