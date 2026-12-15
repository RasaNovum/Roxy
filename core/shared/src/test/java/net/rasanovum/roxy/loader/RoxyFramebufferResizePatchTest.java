package net.rasanovum.roxy.loader;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RoxyFramebufferResizePatchTest {
    private static final String NORMAL_RENDER_PIPELINE = RoxyFramebufferResizePatch.NORMAL_RENDER_PIPELINE;
    private static final String SETUP_DESC = "(Lme/cortex/voxy/client/core/rendering/Viewport;III)I";
    private static final String DEPTH_FRAMEBUFFER = "me/cortex/voxy/client/core/rendering/util/DepthFramebuffer";
    private static final String GL_FRAMEBUFFER = "me/cortex/voxy/client/core/gl/GlFramebuffer";
    private static final String GL_TEXTURE = "me/cortex/voxy/client/core/gl/GlTexture";
    private static final String GL45C = "org/lwjgl/opengl/GL45C";

    @Test
    void detachesAttachmentsBeforeFreeAndResize() throws Exception {
        byte[] original = buildSyntheticNormalRenderPipeline();
        byte[] patched = RoxyFramebufferResizePatch.patchNormalRenderPipeline(original);

        assertNotEquals(original.length, patched.length);
        assertValidBytecode(patched);

        List<String> calls = extractSetupCalls(patched);
        int firstDetach = calls.indexOf(GL45C + ".glNamedFramebufferTexture");
        int colourFree = calls.indexOf(GL_TEXTURE + ".free");
        int fbResize = calls.indexOf(DEPTH_FRAMEBUFFER + ".resize");

        long detachCount = calls.stream().filter(c -> c.equals(GL45C + ".glNamedFramebufferTexture")).count();
        assertEquals(4L, detachCount, "Expected 4 detach calls (fb color/depth + fbSSAO color/depth)");
        assertTrue(firstDetach >= 0 && firstDetach < colourFree, "Detach must happen before freeing textures");
        assertTrue(colourFree > firstDetach && colourFree < fbResize, "Texture free must stay before fb.resize");

        byte[] patchedTwice = RoxyFramebufferResizePatch.patchNormalRenderPipeline(patched);
        assertArrayEquals(patched, patchedTwice);
    }

    @Test
    void leavesUnrelatedClassesUntouched() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/OtherClass", null, "java/lang/Object", null);
        cw.visitEnd();
        byte[] original = cw.toByteArray();
        assertArrayEquals(original, RoxyFramebufferResizePatch.patchNormalRenderPipeline(original));
    }

    @Test
    void patchesRealVoxyNormalRenderPipelineIfPresent() throws Exception {
        Path voxyJar = Path.of("../versions/1.21.1/runs/client/mods/voxy-0.2.16-beta+1.21.11.jar");
        if (!Files.isRegularFile(voxyJar)) return;

        byte[] original;
        try (ZipFile zip = new ZipFile(voxyJar.toFile())) {
            ZipEntry entry = zip.getEntry(NORMAL_RENDER_PIPELINE + ".class");
            if (entry == null) return;
            original = zip.getInputStream(entry).readAllBytes();
        }

        byte[] patched = RoxyFramebufferResizePatch.patchNormalRenderPipeline(original);
        assertValidBytecode(patched);

        List<String> calls = extractSetupCalls(patched);
        long detachCount = calls.stream().filter(c -> c.equals(GL45C + ".glNamedFramebufferTexture")).count();
        int firstDetach = calls.indexOf(GL45C + ".glNamedFramebufferTexture");
        int colourFree = calls.indexOf(GL_TEXTURE + ".free");
        int fbResize = calls.indexOf(DEPTH_FRAMEBUFFER + ".resize");

        assertEquals(4L, detachCount);
        assertTrue(firstDetach >= 0 && firstDetach < colourFree);
        assertTrue(colourFree < fbResize);
    }

    private static byte[] buildSyntheticNormalRenderPipeline() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, NORMAL_RENDER_PIPELINE, null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PRIVATE, "colourTex", "L" + GL_TEXTURE + ";", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PRIVATE, "colourSSAOTex", "L" + GL_TEXTURE + ";", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "fb", "L" + DEPTH_FRAMEBUFFER + ";", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "fbSSAO", "L" + GL_FRAMEBUFFER + ";", null, null).visitEnd();

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PROTECTED, "setup", SETUP_DESC, null, null);
        mv.visitCode();
        Label resize = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "colourTex", "L" + GL_TEXTURE + ";");
        mv.visitJumpInsn(Opcodes.IFNULL, resize);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "colourTex", "L" + GL_TEXTURE + ";");
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GL_TEXTURE, "free", "()V", false);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "colourSSAOTex", "L" + GL_TEXTURE + ";");
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GL_TEXTURE, "free", "()V", false);
        mv.visitLabel(resize);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "fb", "L" + DEPTH_FRAMEBUFFER + ";");
        mv.visitVarInsn(Opcodes.ILOAD, 3);
        mv.visitVarInsn(Opcodes.ILOAD, 4);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, DEPTH_FRAMEBUFFER, "resize", "(II)Z", false);
        mv.visitInsn(Opcodes.POP);
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitInsn(Opcodes.IRETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> extractSetupCalls(byte[] bytecode) {
        ClassNode node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        MethodNode setup = node.methods.stream()
                .filter(m -> "setup".equals(m.name) && SETUP_DESC.equals(m.desc))
                .findFirst()
                .orElseThrow();
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode insn : setup.instructions) {
            if (insn instanceof MethodInsnNode call) {
                calls.add(call.owner + "." + call.name);
            }
        }
        return calls;
    }

    private static void assertValidBytecode(byte[] bytecode) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        Analyzer<BasicValue> analyzer = new Analyzer<>(new BasicVerifier());
        for (MethodNode method : node.methods) {
            analyzer.analyze(node.name, method);
        }
    }
}
