package dev.sakura.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.sakura.SakuraMod;
import dev.sakura.module.impl.Skybox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Render-thread resources for the Skybox module: one cube vertex buffer (POSITION_TEX_COLOR, white,
 * 6 quads like vanilla's End sky) whose faces map into a 3x2 texture atlas, and the atlas texture.
 * Atlas layout: [front(north), right(east), back(south) / left(west), top, bottom].
 * Each face is wound like vanilla buildEndSky (right-hand normal points into the cube).
 */
public final class SkyboxRenderer {
	private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath(SakuraMod.MOD_ID, "skybox");
	private static final int PRESET_FACE = 256;
	private static final String[][] FILE_NAMES = {
			{"front", "north"}, {"right", "east"}, {"back", "south"}, {"left", "west"}, {"top", "up"}, {"bottom", "down"}};

	private static GpuBuffer cube;
	private static DynamicTexture texture;
	private static int loadedVersion = -1;
	private static boolean failed;

	private SkyboxRenderer() {}

	/** Texture to draw, or null to fall back to vanilla (call on the render thread). */
	public static AbstractTexture texture() {
		if (failed) return null;
		if (loadedVersion != Skybox.version() || texture == null) reload();
		return texture;
	}

	/** Cube vertex buffer, built once (call on the render thread). */
	public static GpuBuffer cube() {
		if (failed) return null;
		if (cube == null) {
			try {
				cube = buildCube();
			} catch (RuntimeException e) {
				SakuraMod.LOG.error("Skybox: could not build cube buffer; using the vanilla sky", e);
				failed = true;
			}
		}
		return cube;
	}

	private static void reload() {
		loadedVersion = Skybox.version();
		String name = Skybox.selected();
		NativeImage atlas;
		try {
			atlas = Skybox.BUILT_IN.contains(name) ? preset(name) : loadFolder(Skybox.DIR.resolve(name));
		} catch (IOException | RuntimeException e) {
			SakuraMod.LOG.warn("Skybox '{}' could not be loaded: {}", name, e.toString());
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				mc.player.sendSystemMessage(Component.literal("§d[Skybox]§r couldn't load '" + name + "': " + e.getMessage()
						+ " §7(using Sakura)"));
			}
			atlas = preset("Sakura");
		}
		Minecraft mc = Minecraft.getInstance();
		if (texture != null) mc.getTextureManager().release(TEXTURE_ID);
		texture = new DynamicTexture(() -> "sakuramod skybox", atlas);
		mc.getTextureManager().register(TEXTURE_ID, texture);
	}

	// ------------------------------------------------------------ custom folder

	private static NativeImage loadFolder(Path dir) throws IOException {
		NativeImage[] faces = new NativeImage[6];
		try {
			int size = -1;
			for (int i = 0; i < 6; i++) {
				Path file = find(dir, FILE_NAMES[i]);
				try (InputStream in = Files.newInputStream(file)) {
					faces[i] = NativeImage.read(in);
				}
				NativeImage f = faces[i];
				if (f.getWidth() != f.getHeight()) throw new IOException(file.getFileName() + " is not square");
				if (size < 0) size = f.getWidth();
				if (f.getWidth() != size) throw new IOException("all six images must be the same size");
			}
			if (size > 2048) throw new IOException("images larger than 2048x2048 are not supported");
			NativeImage atlas = new NativeImage(size * 3, size * 2, false);
			for (int i = 0; i < 6; i++) {
				int ox = (i % 3) * size, oy = (i / 3) * size;
				for (int y = 0; y < size; y++) {
					for (int x = 0; x < size; x++) atlas.setPixel(ox + x, oy + y, faces[i].getPixel(x, y));
				}
			}
			return atlas;
		} finally {
			for (NativeImage f : faces) if (f != null) f.close();
		}
	}

	private static Path find(Path dir, String[] names) throws IOException {
		for (String n : names) {
			Path p = dir.resolve(n + ".png");
			if (Files.isRegularFile(p)) return p;
		}
		throw new IOException("missing " + names[0] + ".png");
	}

	// ------------------------------------------------------------ built-in skies

	private static NativeImage preset(String name) {
		int zenith, horizon, ground, stars;
		switch (name) {
			case "Night" -> { zenith = 0xFF050816; horizon = 0xFF1B2A55; ground = 0xFF03040A; stars = 900; }
			case "Sunset" -> { zenith = 0xFF2B1B4D; horizon = 0xFFFF8A3D; ground = 0xFF1A0E1C; stars = 60; }
			case "Void" -> { zenith = 0xFF000000; horizon = 0xFF0A0A10; ground = 0xFF000000; stars = 1400; }
			default -> { zenith = 0xFF3B1E5A; horizon = 0xFFFF9CC8; ground = 0xFF24112B; stars = 220; } // Sakura
		}
		int s = PRESET_FACE;
		NativeImage atlas = new NativeImage(s * 3, s * 2, false);
		for (int face = 0; face < 6; face++) {
			int ox = (face % 3) * s, oy = (face / 3) * s;
			Random rnd = new Random(1234L + face * 7919L + name.hashCode());
			for (int y = 0; y < s; y++) {
				for (int x = 0; x < s; x++) {
					int c;
					if (face == 4) c = zenith;
					else if (face == 5) c = ground;
					else {
						float t = y / (float) (s - 1); // 0 = top edge, 1 = bottom edge
						c = t < 0.5f ? lerp(zenith, horizon, smooth(t * 2f)) : lerp(horizon, ground, smooth((t - 0.5f) * 2f));
					}
					atlas.setPixel(ox + x, oy + y, c);
				}
			}
			// Stars only above the horizon: the whole top face, the upper half of the side faces.
			if (face == 5) continue;
			int count = face == 4 ? stars : stars / 2;
			for (int i = 0; i < count; i++) {
				int x = rnd.nextInt(s);
				int y = face == 4 ? rnd.nextInt(s) : rnd.nextInt(s * 2 / 5);
				int b = 150 + rnd.nextInt(106);
				atlas.setPixel(ox + x, oy + y, 0xFF000000 | (b << 16) | (b << 8) | Math.min(255, b + 20));
			}
		}
		return atlas;
	}

	private static float smooth(float t) { return t * t * (3f - 2f * t); }

	private static int lerp(int a, int b, float t) {
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	// ------------------------------------------------------------ cube

	private static GpuBuffer buildCube() {
		// Face: center c, right r and up u as seen from inside. r x u points into the cube (vanilla winding).
		float[][][] faces = {
				{{0, 0, -1}, {1, 0, 0}, {0, 1, 0}},   // 0 front / north
				{{1, 0, 0}, {0, 0, 1}, {0, 1, 0}},    // 1 right / east
				{{0, 0, 1}, {-1, 0, 0}, {0, 1, 0}},   // 2 back / south
				{{-1, 0, 0}, {0, 0, -1}, {0, 1, 0}},  // 3 left / west
				{{0, 1, 0}, {1, 0, 0}, {0, 0, 1}},    // 4 top (bottom edge meets front)
				{{0, -1, 0}, {1, 0, 0}, {0, 0, -1}},  // 5 bottom (top edge meets front)
		};
		float scale = 100f;
		float eps = 0.5f / (PRESET_FACE * 3f); // keep UVs off the atlas cell borders
		ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize());
		try {
			BufferBuilder b = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			for (int i = 0; i < 6; i++) {
				float[] c = faces[i][0], r = faces[i][1], u = faces[i][2];
				float u0 = (i % 3) / 3f + eps, u1 = (i % 3 + 1) / 3f - eps;
				float v0 = (i / 3) / 2f + eps, v1 = (i / 3 + 1) / 2f - eps;
				vertex(b, c, r, u, -1, 1, scale).setUv(u0, v0).setColor(0xFFFFFFFF);  // top-left
				vertex(b, c, r, u, -1, -1, scale).setUv(u0, v1).setColor(0xFFFFFFFF); // bottom-left
				vertex(b, c, r, u, 1, -1, scale).setUv(u1, v1).setColor(0xFFFFFFFF);  // bottom-right
				vertex(b, c, r, u, 1, 1, scale).setUv(u1, v0).setColor(0xFFFFFFFF);   // top-right
			}
			MeshData mesh = b.buildOrThrow();
			try {
				// 40 = the same usage flags vanilla SkyRenderer#buildEndSky passes for its cube.
				return RenderSystem.getDevice().createBuffer(() -> "sakuramod skybox", 40, mesh.vertexBuffer());
			} finally {
				mesh.close();
			}
		} finally {
			bytes.close();
		}
	}

	private static com.mojang.blaze3d.vertex.VertexConsumer vertex(BufferBuilder b, float[] c, float[] r, float[] u,
			int sr, int su, float scale) {
		float x = (c[0] + sr * r[0] + su * u[0]) * scale;
		float y = (c[1] + sr * r[1] + su * u[1]) * scale;
		float z = (c[2] + sr * r[2] + su * u[2]) * scale;
		return b.addVertex(x, y, z);
	}
}
