package com.example.sololeveling;

import android.content.res.Resources;
import android.graphics.*;

/** Foreground and two independently animated enemy cutouts, loaded once per arena. */
final class CinemaArt {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect crop = new Rect();
    private final RectF dst = new RectF();
    private final LightingColorFilter flash = new LightingColorFilter(0xffffff, 0x985d43);
    private Bitmap hero, enemies;

    void prepare(Resources res, boolean needEnemies) {
        if (hero == null) hero = BitmapFactory.decodeResource(res, R.drawable.cinema_hero);
        if (needEnemies && enemies == null)
            enemies = BitmapFactory.decodeResource(res, R.drawable.cinema_foes);
    }

    void foreground(Canvas c, float width, float screen, float time, float alpha,
                    float light, float recoil, int count) {
        if (alpha <= 0) return;
        float h = screen * (.918f + .006f * (float)Math.sin(time * 2.1f));
        float w = h * 1.5f;
        // Right shoulder stays left of the first enemy even on a tablet.
        float left = Math.min(0, width * (count >= 3 ? .33f : .355f) - w * .63f);
        left -= screen * (.095f * recoil + (1-alpha) * .22f);
        crop.set(0, 0, 1200, 800);
        dst.set(left, screen-h, left+w, screen);
        draw(c, hero, alpha, light);
    }

    void enemy(Canvas c, boolean golem, float x, float feet, float h, float alpha,
               float light, float time, float swing, float recoil) {
        if (golem) crop.set(0, 0, 648, 600);
        else crop.set(656, 0, 1200, 600);
        float w = h * (golem ? 1.08f : .907f);
        float breath = (float)Math.sin(time * (golem ? 1.8f : 2.7f));
        c.save();
        c.translate(x, feet - (golem ? 0 : h * (.038f + .028f * breath)));
        c.rotate(-swing * 11 + recoil * 9 + breath * (golem ? .4f : 1.5f));
        dst.set(-w * .5f, -h * (1 + .009f * breath), w * .5f, 0);
        draw(c, enemies, alpha, light);
        c.restore();
    }

    private void draw(Canvas c, Bitmap image, float opacity, float light) {
        ink.setAlpha((int)(255 * ArenaMotion.unit(opacity)));
        ink.setColorFilter(light > .32f ? flash : null);
        c.drawBitmap(image, crop, dst, ink);
    }
}
