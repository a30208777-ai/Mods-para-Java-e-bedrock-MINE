package br.onemapas.lobisomem;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
 * Lobisomem: humano de dia, lobo gigante a noite.
 * - Transforma a noite (Agache + F). Na LUA CHEIA a transformacao e forcada.
 * - Ao amanhecer volta a forma humana.
 * - Forma de Lobo: maior, rapido, forte, salta alto, visao noturna, fome acelerada.
 * - Fraqueza: armas de OURO (a "prata" do Minecraft) causam dano dobrado.
 */
public final class Lobisomem extends Raca {

    public Lobisomem() {
        super("lobisomem", "Lobisomem", NamedTextColor.DARK_RED, Material.BONE, "Forma de Lobo",
                "Humano de dia, fera a noite.",
                "Lua cheia: transformacao forcada.",
                "Lobo: forca, velocidade e salto.",
                "Fraqueza: armas de ouro (prata).");
    }

    @Override
    public double escala(boolean t) { return t ? 1.3 : 1.0; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (!t) return Map.of(Attribute.MOVEMENT_SPEED, 0.005);
        return Map.of(
                Attribute.MAX_HEALTH, 10.0,
                Attribute.ATTACK_DAMAGE, 5.0,
                Attribute.MOVEMENT_SPEED, 0.04,
                Attribute.JUMP_STRENGTH, 0.15,
                Attribute.SAFE_FALL_DISTANCE, 6.0,
                Attribute.KNOCKBACK_RESISTANCE, 0.3,
                Attribute.STEP_HEIGHT, 0.5);
    }

    @Override
    public Set<String> inimigos() { return Set.of("vampiro"); }

    @Override
    public String podeTransformar(Player p) {
        return ehNoite(p) ? null : "O lobo so desperta a noite...";
    }

    @Override
    public boolean transformacaoForcada(Player p) { return ehNoite(p) && luaCheia(p); }

    @Override
    public boolean destransformacaoForcada(Player p) { return ehDia(p); }

    @Override
    public void aoTransformar(Player p) {
        som(p, Sound.ENTITY_WOLF_BIG_GROWL, 2f, 0.6f);
        som(p, Sound.ENTITY_WOLF_ANGRY_GROWL, 2f, 0.5f);
        particulas(p, Particle.LARGE_SMOKE, 60);
        if (luaCheia(p)) p.sendMessage(Component.text("A lua cheia desperta a fera dentro de voce!", NamedTextColor.DARK_RED));
    }

    @Override
    public void aoDestransformar(Player p) {
        som(p, Sound.ENTITY_WOLF_WHINE, 1f, 0.8f);
        particulas(p, Particle.SMOKE, 30);
    }

    @Override
    public void tick(Player p, boolean t) {
        if (t) {
            efeito(p, PotionEffectType.NIGHT_VISION, 0);
            efeito(p, PotionEffectType.REGENERATION, 0);
            p.setExhaustion(p.getExhaustion() + 0.4f); // fome de lobo
            if (Math.random() < 0.05) som(p, Sound.ENTITY_WOLF_BIG_GROWL, 1f, 0.7f);
        } else if (ehNoite(p)) {
            efeito(p, PotionEffectType.NIGHT_VISION, 0); // sentidos agucados
        }
    }

    @Override
    public double danoCausado(Player p, Entity alvo, double dano, boolean t) {
        if (t && alvo instanceof LivingEntity le) {
            // mordida: sangramento
            le.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.WITHER, 40, 0));
        }
        return dano;
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        if (e instanceof EntityDamageByEntityEvent ed && ed.getDamager() instanceof LivingEntity at && at.getEquipment() != null) {
            ItemStack arma = at.getEquipment().getItemInMainHand();
            if (arma.getType().name().startsWith("GOLDEN_")) {
                p.sendActionBar(Component.text("Prata! Isso queima!", NamedTextColor.RED));
                return dano * 2.0;
            }
        }
        if (t && e.getCause() == EntityDamageEvent.DamageCause.FALL) return dano * 0.5;
        return dano;
    }
}
