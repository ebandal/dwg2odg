# Licensing

dwg2odg is **free for personal use and for classroom teaching and learning**. **Any use by or for an organization needs a paid license**: companies, and also government and public institutions, research institutions and nonprofit organizations.

The legal terms are in [LICENSE](LICENSE): the dwg2odg License 1.0.0, which includes a 30-day evaluation. This page explains those terms in plain words; if it and LICENSE differ, LICENSE governs.

dwg2odg is source-available, not open source: its license is not approved by the OSI.

## Free use

- Personal hobby, learning and personal projects
- Students and teachers using it in a course of a school or university (teaching and learning only)

## When you need a license

Whenever it is used by or for an organization, commercial or not. For example:

- Companies, sole proprietors and freelancers using it for work (internal work included)
- Government bodies, local governments and public institutions
- Public research institutes, and universities using it for research or administration
- Nonprofit organizations and foundations
- Shipping it, or a changed copy of it, inside a product

A person who opens drawings at work for any of these needs the organization's license; personal use covers only use outside such work.

**Evaluation:** any organization may try it free for 30 days before buying.

## dwg2odg and jDwgParser: buy one license

dwg2odg converts drawings with [jDwgParser](https://github.com/ebandal/jDwgParser), a separate program with its own license ([lib/jDwgParser/LICENSE](lib/jDwgParser/LICENSE)).

**A dwg2odg license includes the right to use jDwgParser through dwg2odg.** An organization that buys a dwg2odg license does not need to buy jDwgParser separately to open and convert drawings in LibreOffice with dwg2odg, whatever kind of organization it is.

That right covers only use through dwg2odg. Running jDwgParser on its own (for example the conversion command or the Java API, on servers or in other software) follows jDwgParser's own license: see its [licensing page](lib/jDwgParser/LICENSING.md).

| You want to | Buy |
|---|---|
| Open DWG files in LibreOffice with dwg2odg | **dwg2odg license** (jDwgParser through dwg2odg included) |
| Use jDwgParser commercially on its own, and also dwg2odg | **jDwgParser commercial license**; dwg2odg is included in it |
| Use jDwgParser on its own only | jDwgParser license, as its licensing page says |

## Prices and buying

- dwg2odg license: one per organization (legal entity), perpetual, with updates for versions released within 1 year of purchase. The price depends on the kind of organization and its number of staff. Prices exclude VAT.

| Organization | Up to 50 staff | Up to 300 staff | Over 300 staff |
|---|---|---|---|
| Government, public, research and nonprofit organizations | KRW 490,000 | KRW 990,000 | KRW 1,980,000 |
| Companies, sole proprietors, freelancers | KRW 290,000 | KRW 490,000 | KRW 990,000 |

  After the first year you keep using the versions you have. To get new versions, extend updates for 20% of the license price per year (optional).
- To buy, or to ask for a quote, a tax invoice or a license certificate, email **ebandal@gmail.com** with your organization's name, its kind (company, or government/public/research/nonprofit) and its number of staff.
- The paid license is granted under a written agreement (Korean); a copy of its terms is sent on request with the quote.
- jDwgParser commercial license (dwg2odg included): see the jDwgParser [prices](lib/jDwgParser/LICENSING.md#prices).
- Shipping dwg2odg or jDwgParser inside a product given to customers (OEM) needs a separate agreement.

## Third-party software

dwg2odg runs inside LibreOffice and uses its UNO API. LibreOffice (MPL-2.0) and its Java runtime are installed separately by the user; the `.oxt` package contains none of their code.

The `.oxt` package contains jDwgParser, compiled from its source into the same jar (packages `io.dwg.*`). jDwgParser stays under its own license, which is in the package as `jDwgParser/LICENSE` (and in the jar as `META-INF/LICENSE-jDwgParser`), with its `Required Notice` line. The terms of dwg2odg do not cover jDwgParser; the dwg2odg license gives the right to use jDwgParser through dwg2odg, as described above.

## Trademarks

DWG and AutoCAD are trademarks of Autodesk, Inc. LibreOffice is a trademark of The Document Foundation. dwg2odg is not affiliated with, endorsed by or sponsored by Autodesk or The Document Foundation; these names are used only to describe the file formats and the program it works with.
