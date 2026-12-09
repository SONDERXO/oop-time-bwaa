package pet;

/** The game's pixel hamster. */
public class Hamster extends Pet {
    public Hamster(String name) { super(name); }

    public Hamster(String name, int startingHappiness) { super(name, startingHappiness); }

    @Override public String getSpecies() { return "Hamster"; }

    @Override
    public String getReaction(MoodState mood) {
        switch (mood) {
            case HAPPY:     return getName() + " is zooming around the wheel, cheeks puffed with joy!";
            case NORMAL:    return getName() + " nibbles a seed and watches you work.";
            case GRUMPY:    return getName() + " glares at you with crossed arms, clearly annoyed.";
            case SULKING:   return getName() + " sulks in the corner, staring dramatically at the ceiling.";
            default:        return getName() + " squeaks.";
        }
    }
}
