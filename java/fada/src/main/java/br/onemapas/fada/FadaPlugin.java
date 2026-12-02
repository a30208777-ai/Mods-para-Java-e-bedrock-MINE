package br.onemapas.fada;

import br.onemapas.container.OneMapasContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** Mod de raca: Fada. Precisa do One Mapas Official Mods Container. */
public final class FadaPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        OneMapasContainer.api().registrar(this, new Fada());
    }

    @Override
    public void onDisable() {
        if (OneMapasContainer.plugin() != null) {
            OneMapasContainer.api().desregistrar("fada");
        }
    }
}
