# SpendTide icon

The SpendTide app icon is an original design: a teal-to-mint diagonal gradient
background, a mint disc, and a dark-teal tidal S-wave. The adaptive foreground,
round-icon declaration, and monochrome layer for themed icons live under
`app/src/main/res/drawable/ic_launcher_*.xml` and
`app/src/main/res/mipmap-anydpi-v26/`.

The About screen reuses the same S mark through a separate self-drawn
`ic_brand_mark` vector. The adaptive background, foreground, monochrome, and
brand-mark resources were refreshed together for the final 1.0.0 visual
snapshot.

The preview at [app-icon.png](app-icon.png) is rendered from the actual adaptive
icon resource with a rounded-square mask for documentation. Launchers may use a
circle, squircle, or another mask, and Android 13+ may tint the monochrome
layer.

No third-party launcher artwork is used. See
[THIRD_PARTY_NOTICES.md](../../THIRD_PARTY_NOTICES.md) for interface-icon and
other licensing notes.
