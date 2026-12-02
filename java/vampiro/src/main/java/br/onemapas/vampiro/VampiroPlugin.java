package br.onemapas.vampiro;

import br.onemapas.container.OneMapasContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** Mod de raca: Vampiro. Precisa do One Mapas Official Mods Container. */
public final class VampiroPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        OneMapasContainer.api().registrar(this, new Vampiro());
    }

    @Override
    public void onDisable() {
        if (OneMapasContainer.plugin() != null) {
            OneMapasContainer.api().desregistrar("vampiro");
        }
    }
}
