package br.onemapas.orc;

import br.onemapas.container.OneMapasContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** Mod de raca: Orc. Precisa do One Mapas Official Mods Container. */
public final class OrcPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        OneMapasContainer.api().registrar(this, new Orc());
    }

    @Override
    public void onDisable() {
        if (OneMapasContainer.plugin() != null) {
            OneMapasContainer.api().desregistrar("orc");
        }
    }
}
