package br.onemapas.fada;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.api.Raca;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * Fada: pequena e magica.
 * - Forma normal: minuscula, rapida, sem dano de queda, menos vida.
 * - Forma Alada (Agache + F): ainda menor, VOA, solta po de fada e cura jogadores proximos.
 * - Fraqueza: ferro (armas de ferro causam dano extra).
 */
public final class Fada extends Raca {

    public Fada() {
        super("fada", "Fada", NamedTextColor.LIGHT_PURPLE, Material.GLOW_BERRIES, "Forma Alada",
                "Minuscula e veloz, sem dano de queda.",
                "Forma Alada: voa e espalha po de fada.",
                "Po de fada cura aliados proximos.",
                "Fraqueza: ferro frio.");
    }

    @Override
    public double escala(boolean t) { return t ? 0.3 : 0.5; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (!t) return Map.of(Attribute.MAX_HEALTH, -6.0, Attribute.MOVEMENT_SPEED, 0.03, Attribute.JUMP_STRENGTH, 0.1);
        return Map.of(Attribute.MAX_HEALTH, -6.0, Attribute.MOVEMENT_SPEED, 0.04, Attribute.FLYING_SPEED, 0.04);
    }

    @Override
    public boolean podeVoar(boolean t) { return t; }

    @Override
    public Set<String> inimigos() { return Set.of("orc"); }

    @Override
    public void aoTransformar(Player p) {
        som(p, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 1.6f);
        som(p, Sound.ENTITY_ALLAY_ITEM_TAKEN, 1f, 1.4f);
        particulas(p, Particle.END_ROD, 50);
        particulas(p, Particle.WAX_OFF, 40);
    }

    @Override
    public void aoDestransformar(Player p) {
        som(p, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
        particulas(p, Particle.WAX_OFF, 20);
    }

    @Override
    public void tick(Player p, boolean t) {
        if (!t) {
            if (Math.random() < 0.3) particulas(p, Particle.WAX_OFF, 2);
            return;
        }
        efeito(p, PotionEffectType.SLOW_FALLING, 0);
        particulas(p, Particle.END_ROD, 6);
        particulas(p, Particle.FIREFLY, 4);
        if (Math.random() < 0.1) som(p, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.8f);
        // po de fada: cura aliados (e a si mesma) num raio de 6 blocos
        for (Entity e : p.getNearbyEntities(6, 4, 6)) {
            if (e instanceof Player aliado) {
                aliado.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, true, true, true));
            }
        }
        efeito(p, PotionEffectType.REGENERATION, 0);
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) return 0;
        if (e instanceof org.bukkit.event.entity.EntityDamageByEntityEvent ed
                && ed.getDamager() instanceof org.bukkit.entity.LivingEntity at && at.getEquipment() != null
                && at.getEquipment().getItemInMainHand().getType().name().startsWith("IRON_")) {
            return dano * 1.5;
        }
        return dano;
    }
}
