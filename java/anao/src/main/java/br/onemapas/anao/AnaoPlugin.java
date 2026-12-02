package br.onemapas.anao;

import br.onemapas.container.OneMapasContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** Mod de raca: Anao. Precisa do One Mapas Official Mods Container. */
public final class AnaoPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        OneMapasContainer.api().registrar(this, new Anao());
    }

    @Override
    public void onDisable() {
        if (OneMapasContainer.plugin() != null) {
            OneMapasContainer.api().desregistrar("anao");
        }
    }
}
