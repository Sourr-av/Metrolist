# Backdrop catalog adaptation

Copyright 2025 Kyant

Source: https://github.com/Kyant0/AndroidLiquidGlass/blob/2.0.2/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidButton.kt

Licensed under the Apache License, Version 2.0. See LICENSE.txt in this directory.

Metrolist adapts the button's lens preset and bounded directional stretch in
shared/src/backdropTrial/kotlin/com/metrolist/shared/ui/apple/RememberAppleTrialBackdrop.kt.
The adaptation keeps Metrolist's combinedClickable interaction source, long press,
enabled state and accessibility actions. It observes pointer motion without consuming
it, adds a radial touch highlight, and uses the existing dock shape and dimensions.
The renderer and these license assets are included only when backdropTrial=true.
