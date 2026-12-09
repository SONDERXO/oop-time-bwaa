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
            case CONTENT:   return getName() + " nibbles a seed and watches you work.";
            case UPSET:     return getName() + " sulks in the corner of the enclosure.";
            case MISERABLE: return getName() + " lies flat on the floor, staring at the ceiling.";
            default:        return getName() + " squeaks.";
        }
    }
}
