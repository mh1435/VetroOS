PRODUCT_BRAND := VetroOS
PRODUCT_NAME := vetroos_arm64
PRODUCT_PACKAGES += \
    SystemUILiquidGlassOverlay \
    VetroOS

PRODUCT_PROPERTY_OVERRIDES += \
    ro.surface_flinger.supports_background_blur=1 \
    ro.sf.blurs_are_expensive=0 \
    persist.sys.sf.disable_blurs=0 \
    ro.vetroos.version=4.0-ios27
