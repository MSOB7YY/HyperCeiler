/*
  * This file is part of HyperCeiler.

  * HyperCeiler is free software: you can redistribute it and/or modify
  * it under the terms of the GNU Affero General Public License as
  * published by the Free Software Foundation, either version 3 of the
  * License.

  * This program is distributed in the hope that it will be useful,
  * but WITHOUT ANY WARRANTY; without even the implied warranty of
  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  * GNU Affero General Public License for more details.

  * You should have received a copy of the GNU Affero General Public License
  * along with this program.  If not, see <https://www.gnu.org/licenses/>.

  * Copyright (C) 2023-2025 HyperCeiler Contributions
*/
package com.sevtinge.hyperceiler.hook.module.hook.systemui.other;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import com.sevtinge.hyperceiler.hook.module.base.BaseHook;

import de.robv.android.xposed.XposedHelpers;

// by claude
public class ScreenCornerRadius extends BaseHook {
    private static final int OVERLAY_TOP = 1;
    private static final int OVERLAY_BOTTOM = 3;

    @Override
    public void init() throws NoSuchMethodException {
        final int topRadius = mPrefsMap.getInt("system_ui_screen_corner_radius_top", 0);
        final int bottomRadius = mPrefsMap.getInt("system_ui_screen_corner_radius_bottom", 0);

        findAndHookMethod("com.android.systemui.ScreenDecorations",
            "updateView",
            int.class,
            new MethodHook() {
                @Override
                protected void after(MethodHookParam param) {
                    final int overlayIndex = (int) param.args[0];
                    final int radius = overlayIndex == OVERLAY_TOP ? topRadius : overlayIndex == OVERLAY_BOTTOM ? bottomRadius : 0;
                    if (radius <= 0) return;

                    final View[] overlays = (View[]) XposedHelpers.getObjectField(param.thisObject, "mOverlays");
                    if (overlays == null) return;
                    final View overlay = overlays[overlayIndex];
                    if (!(overlay instanceof ViewGroup overlayGroup)) return;

                    final int rotation = XposedHelpers.getIntField(param.thisObject, "mRotation");
                    final int screenEdge = Math.floorMod(overlayIndex - rotation, 4);
                    overlayGroup.getChildAt(0).setBackground(new EdgeCornersDrawable(screenEdge, radius));
                }
            }
        );
    }

    private static final class EdgeCornersDrawable extends Drawable {
        private static final int EDGE_LEFT = 0;
        private static final int EDGE_TOP = 1;
        private static final int EDGE_RIGHT = 2;
        private static final int EDGE_BOTTOM = 3;

        private static final double CURVE_EXPONENT = 2.525;
        private static final double CURVE_POWER = 2.0 / CURVE_EXPONENT;
        private static final double CIRCLE_DEPTH_RATIO = 1.0 - Math.pow(2.0, -0.5);
        private static final double CURVE_DEPTH_RATIO = 1.0 - Math.pow(2.0, -1.0 / CURVE_EXPONENT);
        private static final float CURVE_SPAN_RATIO = (float) (CIRCLE_DEPTH_RATIO / CURVE_DEPTH_RATIO);
        private static final int CURVE_SEGMENTS = 48;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int screenEdge;
        private final float curveSpan;

        private EdgeCornersDrawable(int screenEdge, int radius) {
            this.screenEdge = screenEdge;
            this.curveSpan = radius * CURVE_SPAN_RATIO;
            paint.setColor(Color.BLACK);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            path.reset();
            final boolean hasTopLeft = screenEdge == EDGE_LEFT || screenEdge == EDGE_TOP;
            final boolean hasTopRight = screenEdge == EDGE_TOP || screenEdge == EDGE_RIGHT;
            final boolean hasBottomLeft = screenEdge == EDGE_LEFT || screenEdge == EDGE_BOTTOM;
            final boolean hasBottomRight = screenEdge == EDGE_RIGHT || screenEdge == EDGE_BOTTOM;
            if (hasTopLeft) addCorner(bounds.left, bounds.top, 1, 1);
            if (hasTopRight) addCorner(bounds.right, bounds.top, -1, 1);
            if (hasBottomLeft) addCorner(bounds.left, bounds.bottom, 1, -1);
            if (hasBottomRight) addCorner(bounds.right, bounds.bottom, -1, -1);
        }

        private void addCorner(float cornerX, float cornerY, int directionX, int directionY) {
            final float spanX = directionX * curveSpan;
            final float spanY = directionY * curveSpan;
            path.moveTo(cornerX, cornerY);
            for (int segment = 0; segment <= CURVE_SEGMENTS; segment++) {
                final double angle = Math.PI / 2.0 * segment / CURVE_SEGMENTS;
                final float insetX = (float) (1.0 - Math.pow(Math.cos(angle), CURVE_POWER));
                final float insetY = (float) (1.0 - Math.pow(Math.sin(angle), CURVE_POWER));
                path.lineTo(cornerX + spanX * insetX, cornerY + spanY * insetY);
            }
            path.close();
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawPath(path, paint);
        }

        @Override
        public void setTintList(ColorStateList tint) {
            final int color = tint == null ? Color.BLACK : tint.getDefaultColor();
            paint.setColor(color);
            invalidateSelf();
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
