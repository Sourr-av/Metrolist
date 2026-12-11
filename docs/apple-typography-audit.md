# Modern SF Pro weight audit and readability adjustment

The user reported that text looked artificially emboldened. The existing code already registers separate SF Pro Text and Display font resources for Normal/400, Medium/500, Semibold/600 and Bold/700 and specifies `FontSynthesis.None`. There is no new manual stroke/embolden implementation to remove.

## Binary inspection (read-only)

Inspected all eight bundled OTFs with fontTools in a temporary tool directory, **without editing font resources**:

| Resource family | Faces / PostScript names | OS/2 weight metadata |
| --- | --- | --- |
| SF Pro Text | SFProText-Regular / Medium / Semibold / Bold | 400 / 500 / 600 / **600** |
| SF Pro Display | SFProDisplay-Regular / Medium / Semibold / Bold | 400 / 500 / 600 / **600** |

All are static fonts (no `fvar`). The glyph outline for `B` differs between all four faces within each family; Bold is not a duplicate Regular file. Both Bold resources identify themselves as Bold in their name/PostScript tables, despite their OS/2 weight field being 600. Compose's existing explicit `Font(...bold, FontWeight.Bold)` registrations remain; font binary metadata is not rewritten. This audit establishes what is bundled/mapped, **not what the device resolver rendered**. A native font/render inspection would be needed to establish that on the phone.

## Adjustment

- Body/Search `row` style: 17sp **Regular/400**, formerly Medium/500.
- Mini-player title: 15sp **Medium/500**, formerly Semibold/600. Removed its redundant Text-level Semibold override so the token is authoritative.
- Real Bold heading resources, Semibold button resources, player title, family threshold (Display at >=20sp), tracking and `FontSynthesis.None` remain unchanged.
- No fonts, font assets, translation catalogs, native platform font APIs or dependencies changed. Legacy typography is untouched.

`AppleTypographyPolicyTest` uses sentinel families to check token weight, family threshold, tracking and no-synthesis policy; it is **not an actual OTF resolver/device font test** and was not executed. Shared style factory visibility is internal solely to permit these pure policy fixtures.

Phone checks: compare empty/typed Search field, history/results, mini title/artist, album and artist headings, menus and large-font/IME states. Confirm the input icon/hint/entered text center consistently and the mini title remains legible against moving list content. No visual accuracy or rendered-font verification is claimed from the sandbox.
