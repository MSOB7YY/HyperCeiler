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
package com.sevtinge.hyperceiler.hook.module.hook.systemui.statusbar.clock;

import com.sevtinge.hyperceiler.hook.module.base.BaseHook;

import de.robv.android.xposed.XposedHelpers;

public class FixFakeClock extends BaseHook {
    @Override
    public void init() throws NoSuchMethodException {
        // HyperOS 1 crashes here when the status bar clock is laid out before the fake clock is created
        findAndHookMethod("com.android.systemui.statusbar.policy.FakeStatusBarClockController", "initState", new MethodHook() {
            @Override
            protected void before(MethodHookParam param) {
                Object fakeClock = XposedHelpers.getObjectField(param.thisObject, "fakeStatusBarClock");
                if (fakeClock == null) param.setResult(null);
            }
        });
    }
}
