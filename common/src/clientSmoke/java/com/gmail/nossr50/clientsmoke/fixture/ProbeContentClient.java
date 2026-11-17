package com.gmail.nossr50.clientsmoke.fixture;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * The client half of {@link ProbeContent}: its monster draws as a zombie. Every loader's probe registers this on a
 * physical client, unconditionally, because a registered entity type with no renderer crashes the client the first
 * time one is in view. A separate class so a dedicated server never loads a renderer class.
 */
public final class ProbeContentClient {

    private ProbeContentClient() {
    }

    public static EntityRendererProvider<Zombie> monsterRenderer() {
        return ZombieRenderer::new;
    }
}
