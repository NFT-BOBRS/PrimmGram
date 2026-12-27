/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

/** How the pet feels. It gets hungry, bored and tired with time, but it never dies and nothing is lost. */
public final class PetLife {
    public enum Mood { ASLEEP, HUNGRY, TIRED, SAD, CALM, HAPPY }

    private static final double HOUR = 3_600_000;
    /** Hours from full to empty while awake, and from tired to rested while asleep. */
    private static final double FOOD_LASTS = 24, JOY_LASTS = 30, ENERGY_LASTS = 20, SLEEP_LASTS = 6;
    private static final int LOW = 25, XP_PER_LEVEL = 25;

    private double food = 70, joy = 70, energy = 90;
    private boolean asleep;
    private int xp;
    private long time;

    public PetLife(long now) {
        time = now;
    }

    /** Moves the clock on. A phone whose clock went back does not harm the pet. */
    public void live(long now) {
        double hours = Math.max(0, now - time) / HOUR;
        time = now;
        if (asleep) {
            final double nap = Math.min(hours, (100 - energy) * SLEEP_LASTS / 100);
            energy += nap * 100 / SLEEP_LASTS;
            food -= nap * 50 / FOOD_LASTS;
            if (energy < 99.99) return;
            asleep = false;
            hours -= nap;
        }
        food = limit(food - hours * 100 / FOOD_LASTS);
        joy = limit(joy - hours * 100 / JOY_LASTS);
        energy = limit(energy - hours * 100 / ENERGY_LASTS);
    }

    private static double limit(double value) {
        return Math.max(0, Math.min(100, value));
    }

    /** False when it is full. */
    public boolean feed() {
        if (food > 92) return false;
        food = limit(food + 30);
        joy = limit(joy + 3);
        xp += 5;
        return true;
    }

    /** False when it is too tired. */
    public boolean play() {
        if (energy < 12) return false;
        joy = limit(joy + 25);
        energy = limit(energy - 10);
        food = limit(food - 4);
        xp += 8;
        return true;
    }

    public void stroke() {
        joy = limit(joy + 6);
    }

    /** Every message the person sends is a crumb of food. */
    public void message() {
        food = limit(food + 2);
        xp++;
    }

    /** Somebody wrote to the person. */
    public void received() {
        joy = limit(joy + 2);
    }

    public void sleep(boolean sleep) {
        asleep = sleep && energy < 99;
    }

    public boolean asleep() {
        return asleep;
    }

    public Mood mood() {
        if (asleep) return Mood.ASLEEP;
        if (food < LOW) return Mood.HUNGRY;
        if (energy < LOW) return Mood.TIRED;
        if (joy < LOW) return Mood.SAD;
        return joy > 60 && food > 45 ? Mood.HAPPY : Mood.CALM;
    }

    /** 1, 2 after 25 points, 3 after 100, 4 after 225 and so on. */
    public int level() {
        return 1 + (int) Math.sqrt(xp / (double) XP_PER_LEVEL);
    }

    public int food() {
        return (int) Math.round(food);
    }

    public int joy() {
        return (int) Math.round(joy);
    }

    public int energy() {
        return (int) Math.round(energy);
    }

    public String write() {
        return food + ";" + joy + ";" + energy + ";" + asleep + ";" + xp + ";" + time;
    }

    /** A new pet when the text is missing or damaged. */
    public static PetLife read(String text, long now) {
        final PetLife life = new PetLife(now);
        final String[] parts = text.split(";");
        if (parts.length != 6) return life;
        try {
            final double food = Double.parseDouble(parts[0]), joy = Double.parseDouble(parts[1]), energy = Double.parseDouble(parts[2]);
            final int xp = Integer.parseInt(parts[4]);
            final long time = Long.parseLong(parts[5]);
            life.food = limit(food);
            life.joy = limit(joy);
            life.energy = limit(energy);
            life.asleep = Boolean.parseBoolean(parts[3]);
            life.xp = Math.max(0, xp);
            life.time = time;
        } catch (NumberFormatException ignored) {
        }
        return life;
    }
}
