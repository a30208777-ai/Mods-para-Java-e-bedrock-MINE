package br.onemapas.deus;

import br.onemapas.container.OneMapasContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** Mod de raca: Deus. Precisa do One Mapas Official Mods Container. */
public final class DeusPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        OneMapasContainer.api().registrar(this, new Deus());
    }

    @Override
    public void onDisable() {
        if (OneMapasContainer.plugin() != null) {
            OneMapasContainer.api().desregistrar("deus");
        }
    }
}
