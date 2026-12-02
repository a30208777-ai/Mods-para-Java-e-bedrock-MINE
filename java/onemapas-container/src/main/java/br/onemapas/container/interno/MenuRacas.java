package br.onemapas.container.interno;

import java.util.ArrayList;
import java.util.List;

import br.onemapas.container.OneMapasContainer;
import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

/** Menu (bau) para escolher a raca. */
public final class MenuRacas implements InventoryHolder {

    private final Inventory inv;
    private final List<String> ids = new ArrayList<>();

    private MenuRacas(OneMapasContainer pl, Player p) {
        int n = pl.racas().size();
        int tamanho = Math.max(9, ((n + 8) / 9) * 9);
        inv = Bukkit.createInventory(this, Math.min(54, tamanho), Component.text("Escolha sua raca", NamedTextColor.DARK_PURPLE));
        String atual = pl.idRaca(p);
        for (Raca r : pl.racas()) {
            if (ids.size() >= 54) break;
            ItemStack item = new ItemStack(r.icone());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(r.nome(), r.cor()).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            for (String linha : r.descricao()) {
                lore.add(Component.text(linha, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.text("Transformacao: " + r.nomeTransformacao(), NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false));
            if (!r.inimigos().isEmpty()) {
                lore.add(Component.text("Inimigos: " + String.join(", ", r.inimigos()), NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
            }
            if (r.permissao() != null) {
                lore.add(Component.text(r.permitida(p) ? "Somente operadores (liberado para voce)" : "Bloqueado: somente operadores",
                        r.permitida(p) ? NamedTextColor.AQUA : NamedTextColor.DARK_RED).decoration(TextDecoration.ITALIC, false));
            }
            if (r.id().equals(atual)) {
                lore.add(Component.text("(sua raca atual)", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(ids.size(), item);
            ids.add(r.id());
        }
    }

    public static void abrir(OneMapasContainer pl, Player p) {
        if (pl.racas().isEmpty()) {
            p.sendMessage(Component.text("Nenhum mod de raca instalado. Instale Lobisomem, Vampiro, Anao, Fada, Elfo ou Orc.", NamedTextColor.RED));
            return;
        }
        p.openInventory(new MenuRacas(pl, p).inv);
    }

    @Override
    public @NotNull Inventory getInventory() { return inv; }

    public static final class Ouvinte implements Listener {
        private final OneMapasContainer pl;

        public Ouvinte(OneMapasContainer pl) { this.pl = pl; }

        @EventHandler
        public void aoClicar(InventoryClickEvent e) {
            if (!(e.getInventory().getHolder(false) instanceof MenuRacas menu)) return;
            e.setCancelled(true);
            if (!(e.getWhoClicked() instanceof Player p)) return;
            if (e.getClickedInventory() != e.getInventory()) return;
            int slot = e.getRawSlot();
            if (slot < 0 || slot >= menu.ids.size()) return;
            p.closeInventory();
            ComandoRaca.escolher(pl, p, menu.ids.get(slot));
        }

        @EventHandler
        public void aoArrastar(InventoryDragEvent e) {
            if (e.getInventory().getHolder(false) instanceof MenuRacas) e.setCancelled(true);
        }
    }
}
