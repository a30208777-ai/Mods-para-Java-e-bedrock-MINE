package br.onemapas.anao;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

/**
 * Anao: mestre das minas.
 * - Forma normal: baixinho, resistente, minera rapido, enxerga no subterraneo, 25% de minerio em dobro.
 * - Furia da Montanha (Agache + F): pele de pedra (armadura e resistencia), forca e mineracao extrema.
 */
public final class Anao extends Raca {

    public Anao() {
        super("anao", "Anao", NamedTextColor.GOLD, Material.IRON_PICKAXE, "Furia da Montanha",
                "Baixo e robusto (+2 coracoes).",
                "Minera rapido, ve no subterraneo.",
                "25% de chance de minerio em dobro.",
                "Furia: pele de pedra e forca.");
    }

    @Override
    public double escala(boolean t) { return t ? 0.85 : 0.72; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (!t) return Map.of(Attribute.MAX_HEALTH, 4.0, Attribute.BLOCK_BREAK_SPEED, 0.3, Attribute.ARMOR, 2.0);
        return Map.of(
                Attribute.MAX_HEALTH, 8.0,
                Attribute.ARMOR, 8.0,
                Attribute.ARMOR_TOUGHNESS, 4.0,
                Attribute.KNOCKBACK_RESISTANCE, 0.7,
                Attribute.ATTACK_DAMAGE, 3.0,
                Attribute.BLOCK_BREAK_SPEED, 0.8,
                Attribute.MOVEMENT_SPEED, -0.01);
    }

    @Override
    public Set<String> inimigos() { return Set.of("orc"); }

    @Override
    public void aoTransformar(Player p) {
        som(p, Sound.BLOCK_ANVIL_LAND, 1f, 0.6f);
        som(p, Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1.5f, 0.8f);
        p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation().add(0, 0.8, 0), 60, 0.4, 0.5, 0.4, 0, Material.STONE.createBlockData());
    }

    @Override
    public void tick(Player p, boolean t) {
        efeito(p, PotionEffectType.HASTE, t ? 2 : 0);
        if (p.getLocation().getY() < 50 || p.getEyeLocation().getBlock().getLightFromSky() == 0) {
            efeito(p, PotionEffectType.NIGHT_VISION, 0);
        }
        if (t) {
            efeito(p, PotionEffectType.RESISTANCE, 0);
            p.setExhaustion(p.getExhaustion() + 0.2f);
        }
    }

    @Override
    public void aoQuebrarBloco(Player p, BlockBreakEvent e, boolean t) {
        Block b = e.getBlock();
        String n = b.getType().name();
        if (!(n.endsWith("_ORE") || n.equals("ANCIENT_DEBRIS"))) return;
        if (Math.random() >= (t ? 0.5 : 0.25)) return;
        ItemStack ferramenta = p.getInventory().getItemInMainHand();
        for (ItemStack drop : b.getDrops(ferramenta, p)) {
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), drop);
        }
        b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 0.5, 0.5), 10, 0.3, 0.3, 0.3, 0);
        som(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        // anoes sao duros: menos dano de explosoes e quedas de blocos
        EntityDamageEvent.DamageCause c = e.getCause();
        if (c == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION || c == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION
                || c == EntityDamageEvent.DamageCause.FALLING_BLOCK) {
            return dano * 0.6;
        }
        return dano;
    }
}
