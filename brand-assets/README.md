# Brand assets (restricted)

The UPNG crest, the name "University of Papua New Guinea" and the motto "Premier University of
PNG and the Pacific" belong to the University of Papua New Guinea. All rights reserved.

They are **not** covered by this repository's code licence. Forks must not use them.

## Rules (see docs/official-app-redesign-proposal.md, section 5.1)

- Use only approved master artwork supplied by UPNG. Never redraw, recolour, crop, rotate,
  outline, animate or add effects to the crest.
- The crest appears only on the welcome screen, Home's header, About, official notice badges and
  store listings. Never as a watermark, pattern or decoration.
- Minimum size: 40 dp tall. Below that, use the wordmark alone.
- Clear space: at least 25% of the crest's height on every side (UPNG's guidelines take precedence).

## Adding the approved crest

The crest is **not in the repository yet**. Until it is, the app shows the wordmark only.

1. Get written authorisation and the master vector artwork from UPNG.
2. Convert it to an Android vector drawable without changing it, and save it as
   `core/designsystem/src/main/res/drawable/upng_crest.xml`.
3. In `core/designsystem/.../Brand.kt`, set `BrandAssets.crest = R.drawable.upng_crest`.
4. Check it on the welcome screen, Home and About in light and dark themes.
