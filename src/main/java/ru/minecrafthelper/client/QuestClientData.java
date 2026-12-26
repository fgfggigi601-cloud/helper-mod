package ru.minecrafthelper.client;

/** Read-only quest snapshot synchronized by the server. */
public final class QuestClientData {
    private static final String[] IDS = {"zombie", "jump", "craft"};
    private static final int[] TARGETS = {1, 10, 1};
    private static final int[] PROGRESS = new int[3];
    private static final boolean[] CLAIMED = new boolean[3];

    private QuestClientData() {}

    public static void update(int zombie, int jump, int craft, boolean zombieClaimed, boolean jumpClaimed, boolean craftClaimed) {
        PROGRESS[0] = zombie; PROGRESS[1] = jump; PROGRESS[2] = craft;
        CLAIMED[0] = zombieClaimed; CLAIMED[1] = jumpClaimed; CLAIMED[2] = craftClaimed;
    }

    public static int progress(String id) { int i = index(id); return i < 0 ? 0 : PROGRESS[i]; }
    public static int target(String id) { int i = index(id); return i < 0 ? 1 : TARGETS[i]; }
    public static boolean claimed(String id) { int i = index(id); return i >= 0 && CLAIMED[i]; }
    public static boolean ready(String id) { return progress(id) >= target(id) && !claimed(id); }
    private static int index(String id) { for (int i=0;i<IDS.length;i++) if (IDS[i].equals(id)) return i; return -1; }
}
