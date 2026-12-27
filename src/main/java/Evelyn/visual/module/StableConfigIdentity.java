package Evelyn.visual.module;

import Evelyn.client.mod.modules.settings.Setting;

public interface StableConfigIdentity {
   String flowerConfigClassId();

   String flowerConfigSettingFieldId(Setting setting);
}
