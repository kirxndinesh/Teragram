# Feedback

Gaps, bugs, confusing steps and ideas found while using OpenDesigner. Each entry has a ready-to-file issue link. Nothing is posted unless you open the link and submit it yourself.

## F-001 · 2026-12-15 · bug
Compose export reads letterSpacingEm from the generated extension, so an owner override of a text.* style letterSpacing (e.g. -0.02em headings) never reaches DesignTokens.kt

[File this as an issue](https://github.com/ckryptickunal/OpenDesigner/issues/new?title=%5Bbug%5D%20Compose%20export%20reads%20letterSpacingEm%20from%20the%20generated%20extension%2C%20so%20...&body=%2A%2AKind%3A%2A%2A%20bug%0A%0A%2A%2AWhat%20happened%20or%20what%20is%20missing%3A%2A%2A%0ACompose%20export%20reads%20letterSpacingEm%20from%20the%20generated%20extension%2C%20so%20an%20owner%20override%20of%20a%20text.%2A%20style%20letterSpacing%20%28e.g.%20-0.02em%20headings%29%20never%20reaches%20DesignTokens.kt%0A%0A%2A%2AOpenDesigner%3A%2A%2A%200.3.1%20%28Python%203.15%29%0A%0A_Filed%20from%20%60engine.py%20feedback%60.%20Please%20remove%20anything%20private%20before%20submitting._&labels=bug%2Cfrom-engine)

## F-002 · 2026-12-15 · bug
Compose export: a DsColors data class with more than about 127 colour tokens fails to load on the JVM (ClassFormatError: Too many arguments in method signature). 143 colours broke it; the export could split colours into groups.

[File this as an issue](https://github.com/ckryptickunal/OpenDesigner/issues/new?title=%5Bbug%5D%20Compose%20export%3A%20a%20DsColors%20data%20class%20with%20more%20than%20about%20127%20colour%20...&body=%2A%2AKind%3A%2A%2A%20bug%0A%0A%2A%2AWhat%20happened%20or%20what%20is%20missing%3A%2A%2A%0ACompose%20export%3A%20a%20DsColors%20data%20class%20with%20more%20than%20about%20127%20colour%20tokens%20fails%20to%20load%20on%20the%20JVM%20%28ClassFormatError%3A%20Too%20many%20arguments%20in%20method%20signature%29.%20143%20colours%20broke%20it%3B%20the%20export%20could%20split%20colours%20into%20groups.%0A%0A%2A%2AOpenDesigner%3A%2A%2A%200.3.1%20%28Python%203.15%29%0A%0A_Filed%20from%20%60engine.py%20feedback%60.%20Please%20remove%20anything%20private%20before%20submitting._&labels=bug%2Cfrom-engine)

## F-003 · 2026-12-15 · gap
There is no command to remove an override (unset). Taking 31 tokens back out needed a hand edit of state.json.

[File this as an issue](https://github.com/ckryptickunal/OpenDesigner/issues/new?title=%5Bgap%5D%20There%20is%20no%20command%20to%20remove%20an%20override%20%28unset%29.%20Taking%2031%20tokens%20ba...&body=%2A%2AKind%3A%2A%2A%20gap%0A%0A%2A%2AWhat%20happened%20or%20what%20is%20missing%3A%2A%2A%0AThere%20is%20no%20command%20to%20remove%20an%20override%20%28unset%29.%20Taking%2031%20tokens%20back%20out%20needed%20a%20hand%20edit%20of%20state.json.%0A%0A%2A%2AOpenDesigner%3A%2A%2A%200.3.1%20%28Python%203.15%29%0A%0A_Filed%20from%20%60engine.py%20feedback%60.%20Please%20remove%20anything%20private%20before%20submitting._&labels=gap%2Cfrom-engine)

## F-004 · 2026-12-16 · bug
Compose export: DsColors is one data class with a constructor parameter per colour; at 125+ colours the JVM rejects it (ClassFormatError: Too many arguments in method signature), so no colour token can be added. Split colours into groups or classes.

[File this as an issue](https://github.com/ckryptickunal/OpenDesigner/issues/new?title=%5Bbug%5D%20Compose%20export%3A%20DsColors%20is%20one%20data%20class%20with%20a%20constructor%20paramete...&body=%2A%2AKind%3A%2A%2A%20bug%0A%0A%2A%2AWhat%20happened%20or%20what%20is%20missing%3A%2A%2A%0ACompose%20export%3A%20DsColors%20is%20one%20data%20class%20with%20a%20constructor%20parameter%20per%20colour%3B%20at%20125%2B%20colours%20the%20JVM%20rejects%20it%20%28ClassFormatError%3A%20Too%20many%20arguments%20in%20method%20signature%29%2C%20so%20no%20colour%20token%20can%20be%20added.%20Split%20colours%20into%20groups%20or%20classes.%0A%0A%2A%2AOpenDesigner%3A%2A%2A%200.3.1%20%28Python%203.15%29%0A%0A_Filed%20from%20%60engine.py%20feedback%60.%20Please%20remove%20anything%20private%20before%20submitting._&labels=bug%2Cfrom-engine)
