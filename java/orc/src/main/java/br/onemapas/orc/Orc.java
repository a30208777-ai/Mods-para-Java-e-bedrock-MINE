package br.onemapas.orc;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.OneMapasContainer;
import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Orc: guerreiro brutal.
 * - Forma normal: grande, mais vida e dano, um pouco mais lento.
 * - Furia Orc (Agache + F): gigante, ROSNA (dano + empurrao em volta), forca e resistencia enormes.
 */
public final class Orc extends Raca {

    public Orc() {
        super("orc", "Orc", NamedTextColor.DARK_GREEN, Material.IRON_AXE, "Furia Orc",
                "Grande e forte (+3 coracoes).",
                "Machados e punhos mais pesados.",
                "Furia: fica gigante e ruge,",
                "empurrando e ferindo quem esta perto.");
    }

    @Override
    public double escala(boolean t) { return t ? 1.45 : 1.15; }

    @Override
    public Map<String, Double> atributos(boolean t) {
        if (!t) return Map.of("max_health", 6.0, "attack_damage", 2.0, "movement_speed", -0.005);
        return Map.of(
                "max_health", 16.0,
                "attack_damage", 7.0,
                "attack_knockback", 1.0,
                "knockback_resistance", 0.8,
                "armor", 4.0,
                "movement_speed", 0.01,
                "step_height", 0.6);
    }

    @Override
    public Set<String> inimigos() { return Set.of("elfo", "anao"); }

    @Override
    public void aoTransformar(Player p) {
        som(p, "entity.ravager.roar", 2f, 0.7f);
        p.getWorld().spawnParticle(Particle.EXPLOSION, p.getLocation().add(0, 1, 0), 3, 0.5, 0.5, 0.5, 0);
        // rugido: fere e empurra quem esta perto (exceto outros orcs)
        for (Entity e : p.getNearbyEntities(5, 3, 5)) {
            if (!(e instanceof LivingEntity le)) continue;
            if (e instanceof Player outro && OneMapasContainer.api().racaDe(outro).map(r -> r.id().equals("orc")).orElse(false)) continue;
            le.damage(6.0, p);
            Vector v = le.getLocation().toVector().subtract(p.getLocation().toVector());
            if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
            le.setVelocity(v.normalize().multiply(1.3).setY(0.5));
        }
    }

    @Override
    public void aoDestransformar(Player p) {
        som(p, "entity.ravager.stunned", 1f, 0.8f);
    }

    @Override
    public void tick(Player p, boolean t) {
        if (t) {
            efeito(p, PotionEffectType.RESISTANCE, 0);
            p.setExhaustion(p.getExhaustion() + 0.5f);
            if (Math.random() < 0.3) particulas(p, Particle.ANGRY_VILLAGER, 1);
            if (Math.random() < 0.04) som(p, "entity.ravager.ambient", 1f, 0.7f);
        }
    }

    @Override
    public double danoCausado(Player p, Entity alvo, double dano, boolean t) {
        String arma = p.getInventory().getItemInMainHand().getType().name();
        if (arma.endsWith("_AXE")) return dano * 1.2;
        return dano;
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        if (e.getCause() == EntityDamageEvent.DamageCause.FIRE || e.getCause() == EntityDamageEvent.DamageCause.FIRE_TICK) {
            return dano * 0.7;
        }
        return dano;
    }
}
