package core;

public class Pet implements PetApi {
    private int happiness;

    public Pet() { this.happiness = 100; }
    public Pet(int happiness) { setHappiness(happiness); }

    @Override
    public void restoreHappiness(int amount) {
        if (amount > 0) happiness = Math.min(100, happiness + amount);
    }

    @Override
    public void applyPenalty(int amount) {
        if (amount > 0) happiness = Math.max(0, happiness - amount);
    }

    @Override
    public int getHappiness() { return happiness; }

    public void setHappiness(int value) { happiness = Math.max(0, Math.min(100, value)); }

    public String getMood() {
        if (happiness >= 75) return "happy";
        if (happiness >= 50) return "normal";
        if (happiness >= 25) return "grumpy";
        return "sulking";
    }
}
