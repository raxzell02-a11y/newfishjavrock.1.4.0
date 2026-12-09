package id.my.javrock.fish;

import org.bukkit.Material;

import java.util.List;

public final class FishModels {

    public record RodTier(
            int tier,
            String name,
            String gradientStart,
            String gradientEnd,
            double price,
            int luckLevel,
            int lureLevel,
            double rareBonusChance,
            List<String> lore
    ) {}

    public record RareFish(
            String id,
            String name,
            String tier,
            Material material,
            String gradientStart,
            String gradientEnd,
            double price,
            int points,
            boolean sellable,
            double weight,
            int minRodTier,
            boolean broadcast
    ) {}

    private FishModels() {}
}
