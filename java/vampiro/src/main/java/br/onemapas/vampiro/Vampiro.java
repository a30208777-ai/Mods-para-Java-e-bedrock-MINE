package br.onemapas.vampiro;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

/**
 * Vampiro: senhor da noite.
 * - Forma normal: forte a noite, rouba vida ao atacar, queima ao sol sem capacete.
 * - Forma de Morcego (Agache + F): fica minusculo, VOA, ve no escuro e e mais rapido.
 * - Fraqueza: sol e armas de MADEIRA (estaca) causam dano dobrado.
 */
public final class Vampiro extends Raca {

    private static final Particle.DustOptions SANGUE = new Particle.DustOptions(Color.fromRGB(140, 0, 0), 1.2f);

    public Vampiro() {
        super("vampiro", "Vampiro", NamedTextColor.DARK_PURPLE, Material.REDSTONE, "Forma de Morcego",
                "Rouba vida ao atacar.",
                "Forte a noite, queima ao sol (use capacete).",
                "Morcego: voa e ve no escuro.",
                "Fraqueza: estacas (armas de madeira).");
    }

    @Override
    public double escala(boolean t) { return t ? 0.35 : 1.0; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (t) return Map.of(Attribute.MOVEMENT_SPEED, 0.03, Attribute.FLYING_SPEED, 0.03, Attribute.MAX_HEALTH, -6.0);
        return Map.of(Attribute.ATTACK_DAMAGE, 1.0, Attribute.MOVEMENT_SPEED, 0.01);
    }

    @Override
    public boolean podeVoar(boolean t) { return t; }

    @Override
    public Set<String> inimigos() { return Set.of("lobisomem"); }

    @Override
    public void aoTransformar(Player p) {
        som(p, Sound.ENTITY_BAT_TAKEOFF, 1.5f, 0.8f);
        p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 1, 0), 60, 0.5, 0.8, 0.5, 0, SANGUE);
        particulas(p, Particle.LARGE_SMOKE, 40);
    }

    @Override
    public void aoDestransformar(Player p) {
        som(p, Sound.ENTITY_BAT_DEATH, 1f, 0.6f);
        particulas(p, Particle.SMOKE, 30);
    }

    @Override
    public void tick(Player p, boolean t) {
        efeito(p, PotionEffectType.NIGHT_VISION, 0);
        if (ehNoite(p)) {
            efeito(p, PotionEffectType.STRENGTH, 0);
            efeito(p, PotionEffectType.SPEED, 0);
        }
        if (t) {
            if (Math.random() < 0.15) som(p, Sound.ENTITY_BAT_AMBIENT, 0.6f, 1.2f);
            p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 0.3, 0), 3, 0.2, 0.2, 0.2, 0, SANGUE);
        }
        // sol
        if (ehDia(p) && soboCeu(p) && !p.isInWater() && p.getWorld().isClearWeather()) {
            ItemStack capacete = p.getInventory().getHelmet();
            if (capacete == null || capacete.getType().isAir() || t) {
                p.setFireTicks(Math.max(p.getFireTicks(), t ? 80 : 40));
                efeito(p, PotionEffectType.WEAKNESS, 0);
                p.sendActionBar(Component.text("O sol queima sua pele!", NamedTextColor.GOLD));
            }
        }
    }

    @Override
    public double danoCausado(Player p, Entity alvo, double dano, boolean t) {
        if (alvo instanceof LivingEntity le && !(le.getType().name().contains("SKELETON") || le.getType().name().contains("ZOMBIE"))) {
            double cura = dano * (t ? 0.5 : 0.25);
            var vida = p.getAttribute(Attribute.MAX_HEALTH);
            double max = vida == null ? 20 : vida.getValue();
            p.setHealth(Math.min(max, p.getHealth() + cura));
            p.setFoodLevel(Math.min(20, p.getFoodLevel() + 1));
            le.getWorld().spawnParticle(Particle.DUST, le.getLocation().add(0, le.getHeight() / 2, 0), 12, 0.3, 0.3, 0.3, 0, SANGUE);
        }
        return dano;
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        if (e instanceof EntityDamageByEntityEvent ed && ed.getDamager() instanceof LivingEntity at && at.getEquipment() != null) {
            ItemStack arma = at.getEquipment().getItemInMainHand();
            if (arma.getType().name().startsWith("WOODEN_")) {
                p.sendActionBar(Component.text("Uma estaca!", NamedTextColor.RED));
                return dano * 2.0;
            }
        }
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) return dano * 0.5;
        return dano;
    }
}
