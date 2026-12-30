// shift2 - ReXGlue Recompiled Project

#include <rex/app/title_app.h>

#include "generated/default/shift2_init.h"

class Shift2App : public rex::app::TitleApp {
 public:
  Shift2App() : TitleApp("shift2", GetRecompiledModule()) {}
};

REX_TITLE_APP(Shift2App)
