package br.onemapas.container.interno;

import java.util.List;

import br.onemapas.container.OneMapasContainer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Itens do Container (iguais aos da versao Bedrock), uteis para quem joga no celular / pelo Bedrock:
 * - Grimorio das Racas: usar = abrir o menu de racas.
 * - Amuleto de Transformacao: usar = transformar / voltar ao normal.
 * Todo jogador recebe os dois na primeira vez que entra. /raca itens entrega de novo.
 */
public final class ItensRaca implements Listener {

    private final OneMapasContainer pl;
    private final NamespacedKey chaveItem;
    private final NamespacedKey chaveKit;

    public ItensRaca(OneMapasContainer pl) {
        this.pl = pl;
        this.chaveItem = new NamespacedKey(pl, "item");
        this.chaveKit = new NamespacedKey(pl, "recebeu_kit");
    }

    private ItemStack criar(Material material, String id, String nome, NamedTextColor cor, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(nome, cor).decoration(TextDecoration.ITALIC, false));
        meta.lore(java.util.Arrays.stream(lore)
                .map(l -> (Component) Component.text(l, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false))
                .toList());
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(chaveItem, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack grimorio() {
        return criar(Material.BOOK, "grimorio", "Grimorio das Racas", NamedTextColor.LIGHT_PURPLE,
                "Use para escolher sua raca.", "One Mapas Official Mods Container");
    }

    public ItemStack amuleto() {
        return criar(Material.AMETHYST_SHARD, "amuleto", "Amuleto de Transformacao", NamedTextColor.LIGHT_PURPLE,
                "Use para transformar / voltar ao normal.", "One Mapas Official Mods Container");
    }

    public void entregar(Player p) {
        for (ItemStack i : List.of(grimorio(), amuleto())) {
            p.getInventory().addItem(i).values().forEach(sobra -> p.getWorld().dropItemNaturally(p.getLocation(), sobra));
        }
        p.sendMessage(Component.text("Voce recebeu o Grimorio das Racas e o Amuleto de Transformacao!", NamedTextColor.GOLD));
    }

    private String idDe(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(chaveItem, PersistentDataType.STRING);
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!pl.getConfig().getBoolean("dar-itens-ao-entrar", true)) return;
        if (p.getPersistentDataContainer().has(chaveKit)) return;
        p.getPersistentDataContainer().set(chaveKit, PersistentDataType.BYTE, (byte) 1);
        entregar(p);
    }

    @EventHandler
    public void aoUsar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String id = idDe(e.getItem());
        if (id == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        if (id.equals("grimorio")) {
            MenuRacas.abrir(pl, p);
        } else if (id.equals("amuleto")) {
            if (pl.racaDe(p).isEmpty()) {
                MenuRacas.abrir(pl, p);
            } else {
                pl.transformar(p, !pl.transformado(p), false);
            }
        }
    }
}
