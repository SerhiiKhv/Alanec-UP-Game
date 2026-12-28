package com.example.sololeveling;

/** Screen-space blocking for the shoulder shot. All dimensions are in physical pixels. */
final class CinemaStage {
    final float x, ground, height, nameWidth, z;

    CinemaStage(float width, float screen, float dp, int index, int count, String role) {
        boolean back = count >= 3 && index % 2 == 1;
        boolean large = role.equals("TANK") || role.equals("BOSS");
        float lane = width * .60f / count;
        x = count == 1 ? width * .69f : count == 2 ? width * (.62f + .225f * index)
                : width * .38f + lane * (index + .5f);
        nameWidth = Math.min(102 * dp, lane - 5 * dp);
        float floor = Math.min(screen * .67f, screen - Math.min(105 * dp, screen * .35f));
        ground = floor - (back ? screen * .083f : 0);
        float desired = screen * (large ? .42f : .35f) * (back ? .83f : 1);
        float available = ground - 88 * dp;
        height = Math.max(32 * dp, Math.min(available,
                Math.min(desired, lane * (count < 3 ? .93f : 1.06f))));
        z = back ? -1 : .4f;
    }

    static float closeUp(String kind, boolean playerActing, float progress) {
        if (!playerActing || kind.equals("SUPPORT")) return 1;
        return 1 - ArenaMotion.ease(progress / .14f) * ArenaMotion.ease((1 - progress) / .14f);
    }
}
