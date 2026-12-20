---
name: vetsmod Unit Tests
description: Every JUnit test class under src/test/java: its subject, the contract the suite pins down, and for each test method a summary plus exactly what each of its assertions checks
type: project
---
# vetsmod unit tests

What each test under [`src/test/java/org/wynnvets/`](../src/test/java/org/wynnvets/) checks, grouped by package. How the harness works (what a test can load, the seam rules, how to run it) is owned by the harness bullet in [CLAUDE.md](CLAUDE.md), and this doc does not restate it.

Each class section names the test file and its subject and says what the suite as a whole pins down. Where the class has assertion helpers, it says what each one checks. Then it lists every `@Test` method in file order: a one-line summary, and beneath it one bullet per assertion statement in source order, giving the expression, the relation and the expected value. Bullets that cover several parallel statements list every input and its expected result. A test with no assertion statement says what makes it pass.

When you add, rename or delete a test, or change what it asserts, update its entry here in the same commit.

## Packages

- [`org.wynnvets`](#orgwynnvets) — [`LocaleFoldTripwireTest`](#localefoldtripwiretest), [`WynncraftGateTripwireTest`](#wynncraftgatetripwiretest)
- [`org.wynnvets.api`](#orgwynnvetsapi) — [`InboundAckRouterTest`](#inboundackroutertest), [`MojangApiTest`](#mojangapitest), [`PendingAcksTest`](#pendingackstest), [`SerializedSenderTest`](#serializedsendertest), [`V1ApiManagerFramesTest`](#v1apimanagerframestest), [`V1ApiManagerOutboundAuthTest`](#v1apimanageroutboundauthtest), [`WsClientLossTest`](#wsclientlosstest)
- [`org.wynnvets.chat`](#orgwynnvetschat) — [`BannedCharsTest`](#bannedcharstest), [`ChatHookGateTest`](#chathookgatetest), [`ClickSafetyTest`](#clicksafetytest), [`GuildChatLineTest`](#guildchatlinetest), [`GuildLineBodyTest`](#guildlinebodytest), [`LegacyTextParserTest`](#legacytextparsertest), [`MessageBodyFormatterTest`](#messagebodyformattertest), [`NickResolverTest`](#nickresolvertest), [`OutboundDisplayHandlerTest`](#outbounddisplayhandlertest), [`PillCodecTest`](#pillcodectest), [`PrependTest`](#prependtest), [`RankDisplayMapTest`](#rankdisplaymaptest)
- [`org.wynnvets.chat.dispatcher`](#orgwynnvetschatdispatcher) — [`DispatchCoordinatorTest`](#dispatchcoordinatortest), [`FindDispatcherTest`](#finddispatchertest), [`GuildChatDispatcherTest`](#guildchatdispatchertest), [`MessageFanoutDispatcherTest`](#messagefanoutdispatchertest)
- [`org.wynnvets.chat.emote`](#orgwynnvetschatemote) — [`EmojiTableTest`](#emojitabletest), [`EmoteFormatterTest`](#emoteformattertest), [`EmoteResolverTest`](#emoteresolvertest)
- [`org.wynnvets.chat.rewriter`](#orgwynnvetschatrewriter) — [`EncourageUpdateRewriterTest`](#encourageupdaterewritertest)
- [`org.wynnvets.chat.spoiler`](#orgwynnvetschatspoiler) — [`SpoilerCodecTest`](#spoilercodectest)
- [`org.wynnvets.commands`](#orgwynnvetscommands) — [`CautionCommandsTest`](#cautioncommandstest), [`CommandCompletionSyncTest`](#commandcompletionsynctest), [`CommandRegistryTest`](#commandregistrytest), [`HelpCommandsTest`](#helpcommandstest), [`InviteGateTest`](#invitegatetest)
- [`org.wynnvets.config`](#orgwynnvetsconfig) — [`NamedColorTest`](#namedcolortest), [`ShippedConfigTest`](#shippedconfigtest), [`VetsConfigDefaultsTest`](#vetsconfigdefaultstest), [`VetsConfigKeysTest`](#vetsconfigkeystest), [`VetsConfigSchemaTest`](#vetsconfigschematest)
- [`org.wynnvets.datamodels`](#orgwynnvetsdatamodels) — [`UserTest`](#usertest)
- [`org.wynnvets.distribute`](#orgwynnvetsdistribute) — [`DistributeRunsTest`](#distributerunstest), [`MembersGuiTest`](#membersguitest)
- [`org.wynnvets.distribute.command`](#orgwynnvetsdistributecommand) — [`NameOrSelectorArgumentTest`](#nameorselectorargumenttest)
- [`org.wynnvets.distribute.distributor`](#orgwynnvetsdistributedistributor) — [`GraidsDistributorTest`](#graidsdistributortest), [`MemberSlotPresserTest`](#memberslotpressertest), [`ObjectivesDistributorTest`](#objectivesdistributortest), [`RandomDistributorTest`](#randomdistributortest), [`SplitDistributorTest`](#splitdistributortest)
- [`org.wynnvets.distribute.recipients`](#orgwynnvetsdistributerecipients) — [`NameResolverTest`](#nameresolvertest), [`NoAspectsFilterTest`](#noaspectsfiltertest)
- [`org.wynnvets.extras`](#orgwynnvetsextras) — [`ExtrasCommandsTest`](#extrascommandstest)
- [`org.wynnvets.extras.emotes`](#orgwynnvetsextrasemotes) — [`EmotesCommandTest`](#emotescommandtest)
- [`org.wynnvets.extras.panorama`](#orgwynnvetsextraspanorama) — [`PanoramaCommandTest`](#panoramacommandtest)
- [`org.wynnvets.extras.sudoku`](#orgwynnvetsextrassudoku) — [`SudokuBoardTest`](#sudokuboardtest), [`SudokuClientTest`](#sudokuclienttest), [`SudokuGridTest`](#sudokugridtest)
- [`org.wynnvets.fetcher.lookup`](#orgwynnvetsfetcherlookup) — [`MojangCooldownTest`](#mojangcooldowntest), [`PlayerLookupTest`](#playerlookuptest)
- [`org.wynnvets.fetcher.lookup.providers`](#orgwynnvetsfetcherlookupproviders) — [`PlayerDbProviderTest`](#playerdbprovidertest), [`VetsSnapshotProviderTest`](#vetssnapshotprovidertest)
- [`org.wynnvets.fetcher.ondemand`](#orgwynnvetsfetcherondemand) — [`CheckReportRendererTest`](#checkreportrenderertest), [`LeaderboardFetcherTest`](#leaderboardfetchertest), [`OnlineMemberServiceTest`](#onlinememberservicetest), [`ReturnersRosterProbeTest`](#returnersrosterprobetest), [`TimeLabelsTest`](#timelabelstest)
- [`org.wynnvets.fetcher.polling`](#orgwynnvetsfetcherpolling) — [`LaurelPollerTest`](#laurelpollertest), [`PolledJsonMapTest`](#polledjsonmaptest), [`PolledJsonTest`](#polledjsontest), [`PollingServiceTest`](#pollingservicetest), [`StaffRanksPollerTest`](#staffrankspollertest)
- [`org.wynnvets.guild`](#orgwynnvetsguild) — [`GuildCheckResultTest`](#guildcheckresulttest), [`GuildCheckerOwnerTest`](#guildcheckerownertest), [`RegistrationTierTest`](#registrationtiertest), [`ReturnersReauthTest`](#returnersreauthtest), [`StaffRankCheckerTest`](#staffrankcheckertest)
- [`org.wynnvets.items`](#orgwynnvetsitems) — [`ItemDefinitionsTest`](#itemdefinitionstest), [`LegacyLoreTextTest`](#legacyloretexttest), [`LegacyTooltipRendererTest`](#legacytooltiprenderertest), [`ScreenshotLatchTest`](#screenshotlatchtest)
- [`org.wynnvets.laurels`](#orgwynnvetslaurels) — [`LaurelCommandsTest`](#laurelcommandstest), [`LaurelMetricTest`](#laurelmetrictest), [`StreakCrawlTest`](#streakcrawltest)
- [`org.wynnvets.listeners`](#orgwynnvetslisteners) — [`PartyRosterListenerTest`](#partyrosterlistenertest), [`RankChangeListenerTest`](#rankchangelistenertest), [`UrlWrapJoinerTest`](#urlwrapjoinertest), [`WynntilsEventListenerTest`](#wynntilseventlistenertest)
- [`org.wynnvets.logging`](#orgwynnvetslogging) — [`VetsLoggerTest`](#vetsloggertest)
- [`org.wynnvets.mwe.anni`](#orgwynnvetsmweanni) — [`AnniPartyReporterTest`](#annipartyreportertest)
- [`org.wynnvets.mwe.anni.aggressive`](#orgwynnvetsmweanniaggressive) — [`GhostsPromptHandlerTest`](#ghostsprompthandlertest)
- [`org.wynnvets.mwe.anni.bossbar`](#orgwynnvetsmweannibossbar) — [`VetsBossBarContentBuilderTest`](#vetsbossbarcontentbuildertest)
- [`org.wynnvets.mwe.anni.command`](#orgwynnvetsmweannicommand) — [`AnniRsvpCommandTest`](#annirsvpcommandtest)
- [`org.wynnvets.mwe.anni.mode`](#orgwynnvetsmweannimode) — [`AnniModeTest`](#annimodetest)
- [`org.wynnvets.mwe.anni.network`](#orgwynnvetsmweanninetwork) — [`AnniRsvpClientTest`](#annirsvpclienttest)
- [`org.wynnvets.mwe.anni.outline`](#orgwynnvetsmweannioutline) — [`AnniOutlinePaletteTest`](#annioutlinepalettetest)
- [`org.wynnvets.mwe.anni.render`](#orgwynnvetsmweannirender) — [`AnniCommandRendererTest`](#annicommandrenderertest), [`AnniHoverBuilderTest`](#annihoverbuildertest), [`AnniOnboardingBlocksTest`](#annionboardingblockstest), [`AnniStatusSectionsTest`](#annistatussectionstest)
- [`org.wynnvets.mwe.anni.state`](#orgwynnvetsmweannistate) — [`AnniSnapshotsTest`](#annisnapshotstest), [`AnniWindowsTest`](#anniwindowstest)
- [`org.wynnvets.rendering.colors`](#orgwynnvetsrenderingcolors) — [`ColorMathTest`](#colormathtest), [`RecoloursTest`](#recolourstest), [`VanillaGuiColorsTest`](#vanillaguicolorstest)
- [`org.wynnvets.rendering.image`](#orgwynnvetsrenderingimage) — [`PixelDrawingTest`](#pixeldrawingtest), [`PixelsTest`](#pixelstest), [`PngCodecTest`](#pngcodectest)
- [`org.wynnvets.rendering.panorama`](#orgwynnvetsrenderingpanorama) — [`HostedCubeMapTextureTest`](#hostedcubemaptexturetest), [`HostedPanoramaTest`](#hostedpanoramatest), [`PanoramaDownloadsTest`](#panoramadownloadstest)
- [`org.wynnvets.rendering.territory`](#orgwynnvetsrenderingterritory) — [`TerritoryLineManagerTest`](#territorylinemanagertest)
- [`org.wynnvets.retro`](#orgwynnvetsretro) — [`LivePackTest`](#livepacktest), [`RetroCommandsTest`](#retrocommandstest), [`RetroModeManagerTest`](#retromodemanagertest), [`WynntilsConfigOverridesTest`](#wynntilsconfigoverridestest)
- [`org.wynnvets.retro.manifest`](#orgwynnvetsretromanifest) — [`AssetSectionsTest`](#assetsectionstest), [`ManifestParserTest`](#manifestparsertest), [`ModelSectionsTest`](#modelsectionstest), [`PartSectionsTest`](#partsectionstest), [`RetroPartTest`](#retroparttest), [`ScreenSectionsTest`](#screensectionstest), [`ShippedAssetsTest`](#shippedassetstest), [`ShippedBundledArtTest`](#shippedbundledarttest), [`ShippedEquipmentTest`](#shippedequipmenttest), [`ShippedItemModelsTest`](#shippeditemmodelstest), [`ShippedManifestTest`](#shippedmanifesttest), [`ShippedOldClientsTest`](#shippedoldclientstest), [`ShippedPanoramaTest`](#shippedpanoramatest), [`ShippedPartsTest`](#shippedpartstest), [`ShippedPotionsTest`](#shippedpotionstest), [`ShippedScreensTest`](#shippedscreenstest), [`ShippedStacksTest`](#shippedstackstest), [`ShippedTexturesTest`](#shippedtexturestest), [`ShippedVanillaTweaksTest`](#shippedvanillatweakstest), [`StackSectionsTest`](#stacksectionstest), [`TextureSectionsTest`](#texturesectionstest)
- [`org.wynnvets.retro.pack`](#orgwynnvetsretropack) — [`HttpRangesTest`](#httprangestest), [`OldClientFetchTest`](#oldclientfetchtest), [`OldClientsTest`](#oldclientstest), [`PackFilesTest`](#packfilestest), [`RetroPackInjectorTest`](#retropackinjectortest), [`RetroPackResourcesTest`](#retropackresourcestest), [`ZipDirectoryTest`](#zipdirectorytest)
- [`org.wynnvets.retro.pack.generate`](#orgwynnvetsretropackgenerate) — [`BundledArtTest`](#bundledarttest), [`DrawnArtTest`](#drawnarttest), [`GenerationStepsTest`](#generationstepstest), [`ModelJsonTest`](#modeljsontest), [`PackOutputTest`](#packoutputtest), [`RetroPackGeneratorTest`](#retropackgeneratortest), [`RetroSourcesTest`](#retrosourcestest), [`TintFactorsTest`](#tintfactorstest)
- [`org.wynnvets.retro.render`](#orgwynnvetsretrorender) — [`IdentityMemoTest`](#identitymemotest), [`RetroAccessoriesTest`](#retroaccessoriestest), [`RetroContainerTitlesTest`](#retrocontainertitlestest), [`RetroGuardTest`](#retroguardtest), [`RetroHeartFlashTest`](#retroheartflashtest), [`RetroHudGlyphsTest`](#retrohudglyphstest), [`RetroHudReadingsTest`](#retrohudreadingstest), [`RetroHudTest`](#retrohudtest), [`RetroInventoryEffectsTest`](#retroinventoryeffectstest), [`RetroSlotIconsTest`](#retrosloticonstest), [`RetroSlotValuesTest`](#retroslotvaluestest), [`RetroSlotsTest`](#retroslotstest), [`RetroStackModelsTest`](#retrostackmodelstest), [`RetroStacksTest`](#retrostackstest)
- [`org.wynnvets.retro.rules`](#orgwynnvetsretrorules) — [`ModelRulesTest`](#modelrulestest), [`OldClientRulesTest`](#oldclientrulestest), [`PartFilterTest`](#partfiltertest), [`RetroAssetIdsTest`](#retroassetidstest), [`RuleUsageTest`](#ruleusagetest), [`TextureRulesTest`](#texturerulestest)
- [`org.wynnvets.util`](#orgwynnvetsutil) — [`AtomicFoldersTest`](#atomicfolderstest), [`ConfigValueTextTest`](#configvaluetexttest), [`DurationsTest`](#durationstest), [`HttpClientsTest`](#httpclientstest), [`JsonTest`](#jsontest), [`PlayerNamesTest`](#playernamestest), [`TickDelaysTest`](#tickdelaystest), [`UuidsTest`](#uuidstest)

## `org.wynnvets`

### `LocaleFoldTripwireTest`

Test: [`LocaleFoldTripwireTest.java`](../src/test/java/org/wynnvets/LocaleFoldTripwireTest.java) · Subject: the mod's own source tree (`src/main/java` and `src/client/java`), scanned as text

This is a build tripwire, not a unit test of one class. Under a Turkish or Azeri default locale a no-argument `toLowerCase()` or `toUpperCase()` turns `I` into dotless `ı` and `i` into dotted `İ`, so every case fold in the mod must pass `Locale.ROOT`. The suite reads every `.java` file under the two source roots from disk, matches the line-level regex `.toLowerCase()` / `.toUpperCase()` with empty parentheses, and fails naming each `file:line`. Comments are scanned too, and test sources are not.

- **`noSourceFoldsCaseWithTheDefaultLocale`**: Walks `src/main/java` and `src/client/java` (asserting both directories exist relative to the project directory) and asserts that no line contains a bare `toLowerCase()` or `toUpperCase()` call.
  - For each `root` in `src/main/java` and `src/client/java`: `Files.isDirectory(Path.of(root))` is true, resolved against the working directory.
  - `hits` equals `List.of()`, where `hits` collects `file:line` for every line under those two roots (`.java` files only) that matches `.toLowerCase()` or `.toUpperCase()` with empty parentheses. Comments count.

### `WynncraftGateTripwireTest`

Test: [`WynncraftGateTripwireTest.java`](../src/test/java/org/wynnvets/WynncraftGateTripwireTest.java) · Subject: the mod's own client source tree (`src/client/java/org/wynnvets`), scanned as text

This is a build tripwire, not a unit test of one class. vetsmod does nothing off Wynncraft, so every hook that runs on every server must ask `ServerConnectionListener.onWynncraft()`. The suite strips comments and counts hooks and mentions of the bare name `onWynncraft` (a call or a method reference; `isLiveOnWynncraft` is neither). A class short of mentions must be in the test's exempt list for that kind of hook, which gives each class's reason. It and `LocaleFoldTripwireTest` list the sources through `SourceTree.javaFiles`, which asserts that its root is a directory.

`check(root, hook, exempt, perHook)` asserts that no class under it has hooks with too few mentions and no exemption (`ungated` equals `List.of()`), and that every exemption is still used (`unused` equals `Set.of()`). With `perHook` a class needs one mention for each hook, otherwise one in all.

- **`everyMixinInjectorAsksForWynncraft`**: Each mixin injector (`@Inject`, `@Redirect`, `@Modify…`, `@Wrap…`, `@Overwrite`) has its own mention, or its class is exempt.
  - `check` over the `mixin` package, per hook, with eight exempt classes: `GuildChatCommandMixin`, `PanoramaRendererMixin` and the six retro mixins.
- **`everyFabricCallbackAsksForWynncraft`**: Each class that registers a Fabric callback (`…Events.X.register(` or `…Callback.EVENT.register(`) or uses `HudElementRegistry` has a mention, or is exempt.
  - `check` over the whole client tree, per class, with six exempt classes: `AggressiveAlertDispatcher`, `AnniZoneLineRenderer`, `GhostsPromptHandler`, `CommandCompletionSync`, `QueueDetector` and `WynntilsConfigOverrides`.

## `org.wynnvets.api`

### `InboundAckRouterTest`

Test: [`InboundAckRouterTest.java`](../src/test/java/org/wynnvets/api/InboundAckRouterTest.java) · Subject: [`InboundAckRouter`](../src/client/java/org/wynnvets/api/InboundAckRouter.java)

`InboundAckRouter.route` handles the untyped `{"status": ...}` acks that arrive on the v1 inbound socket and decides whether each one resolves a pending staff-action callback, is an auth ack, or is only logged. This suite pins the non-auth routing: which acks answer a callback pending in `V1ApiManager.pendingAcks`, which one, and which leave the pending callbacks alone. An ack that echoes a request id (`req`) goes to that id's callback only; the tests that leave both echo flags (`helloEchoesReq`, `ackEchoedReq`) false pin the eldest-first pairing used against a server that does not echo ids (legacy mode). The auth-ok and auth-failure branches are not driven because they reach `VetsConfig`, which cannot initialise outside a game launch, so the two tests that keep an error out of the auth-failure branch see it through the confirmed staff state, which that branch clears before anything else. A recording callback stands in for the staff-action callbacks, registered through a `pending(name)` helper that returns its request id, and `reset` (run before and after each test) clears the static auth state, drains `pendingAcks` and clears both echo flags.

- **`eachStaffActionShapeRoutesToTheHeadCallback`** (legacy mode): Acks carrying `kind`, `triggered`, `total_points`, `target_uuid`, or status `would_trigger` each hand the full ack to the single queued callback and empty the queue.
  - For each `shape` in the five JSON ack strings (`{"status":"ok","kind":"caution"}`, `{"status":"ok","triggered":false}`, `{"status":"ok","total_points":3}`, `{"status":"ok","target_uuid":"<TARGET>"}` with `TARGET` = `0a1b2c3d-1111-2222-3333-444455556666`, `{"status":"would_trigger"}`): after `InboundAckRouter.route` of that ack with one `head` callback queued, `calls` equals `List.of("head " + shape)`, i.e. the head callback received exactly that ack re-serialised.
  - For the same five shapes: `V1ApiManager.pendingAcks` is empty after routing, i.e. the head callback was taken.
- **`twoPendingCallbacksResolveInSendOrder`** (legacy mode): Two queued callbacks receive two successive `total_points` acks first-in, first-out, each getting its own ack.
  - After queueing callbacks `first` then `second` and routing acks `{"status":"ok","total_points":1}` then `{"status":"ok","total_points":2}`, `calls` equals `["first {\"status\":\"ok\",\"total_points\":1}", "second {\"status\":\"ok\",\"total_points\":2}"]`: first ack went to `first`, second to `second`.
- **`anOrphanErrorPopsThePendingCallback`** (legacy mode): A `status:"error"` ack with no auth ack awaited and a callback pending is delivered to that callback, and the queue empties.
  - After routing `{"status":"error","detail":"no such player"}` with one `head` callback queued, `calls` equals `["head {\"status\":\"error\",\"detail\":\"no such player\"}"]`.
  - `V1ApiManager.pendingAcks` is empty after that route.
- **`anAuthRejectedErrorGoesToAPendingCallbackWhenNoAuthAckIsAwaited`** (legacy mode): An `"auth rejected: x"` error goes to the pending callback when no auth ack is awaited, and the confirmed-staff flag and rank (`"chief"`) stay unchanged.
  - With `confirmedStaff` true, rank `"chief"`, no auth ack awaited and one `head` callback queued, routing `{"status":"error","detail":"auth rejected: x"}` leaves `calls` equal to `["head {\"status\":\"error\",\"detail\":\"auth rejected: x\"}"]`.
  - `SessionAuthState.confirmedStaff` is still true after that route.
  - `SessionAuthState.confirmedStaffRank` still equals `"chief"` after that route.
- **`aStaffShapedErrorWithAnEmptyQueueIsSwallowed`**: A staff-shaped error (has `target_uuid`, detail `"auth rejected: x"`) with an empty queue is swallowed before the auth-failure branch, so the confirmed staff state (`true`, `"chief"`) is untouched.
  - `SessionAuthState.confirmedStaff` is still true after routing `{"status":"error","detail":"auth rejected: x","target_uuid":"<TARGET>"}` with an empty callback queue and no auth ack awaited.
  - `SessionAuthState.confirmedStaffRank` still equals `"chief"`.
- **`aPlainErrorWithNothingPendingIsNotAnAuthFailure`**: A plain `"rate limited"` error with an empty queue leaves the confirmed staff state (`true`, `"chief"`) untouched, so it stays out of the auth-failure branch.
  - `SessionAuthState.confirmedStaff` is still true after routing `{"status":"error","detail":"rate limited"}` with an empty callback queue.
  - `SessionAuthState.confirmedStaffRank` still equals `"chief"` after that route.
- **`aTierKeyKeepsAWouldTriggerAckOutOfTheQueue`**: A `would_trigger` ack that also carries `tier` is treated as auth-shaped: the pending callback is not called and stays queued.
  - After routing `{"status":"would_trigger","tier":"member"}` with one `head` callback queued, `calls` is empty (callback not invoked).
  - `V1ApiManager.pendingAcks.size()` equals 1 (callback still pending).
- **`aFrameWithoutStatusIsIgnored`**: A frame with no `status` key does not invoke or remove the pending callback.
  - After routing `{"kind":"caution"}` (no `status`) with one `head` callback queued, `calls` is empty.
  - `V1ApiManager.pendingAcks.size()` equals 1.
- **`aPlainOkAckLeavesAPendingCallbackQueued`**: A bare `{"status":"ok"}` ack matches no staff-action shape, so the pending callback is not called and stays queued.
  - After routing `{"status":"ok"}` with one `head` callback queued, `calls` is empty.
  - `V1ApiManager.pendingAcks.size()` equals 1.
- **`anErrorCarryingAReqAnswersOnlyThatCallback`**: With the hello flag set and callbacks `first` then `second` pending, an error ack carrying `second`'s id goes to `second` only. Before ids the eldest callback took it.
  - After routing `{"status":"error","detail":"no such player","req":"<second>"}`, `calls` equals `["second " + that ack]`.
  - `pendingAcks.size()` equals 1 (`first` still waiting).
- **`anAckCarryingAReqIsMatchedByIdEvenWithoutTheHelloFlag`**: An echoed id is matched with both flags false, and it sets `ackEchoedReq`.
  - `calls` equals `["head " + {"status":"ok","total_points":3,"req":"<head>"}]`.
  - `V1ApiManager.ackEchoedReq` and `V1ApiManager.serverEchoesReq()` are true.
- **`anAckForAnUnknownReqIsDroppedWithoutTouchingThePendingCallback`**: An ok and an error ack carrying an id with no callback (`zzzzzzzz`) answer nobody.
  - `calls` is empty and `pendingAcks.size()` equals 1.
- **`aReqlessErrorPopsNothingOnceTheServerEchoesIds`**: With the hello flag set, an error with no id (`Inbound processing is disabled`, as a refused guild forward gets) leaves the pending callback alone.
  - `calls` is empty.
  - `pendingAcks.size()` equals 1.
- **`aRelaysAckReachesItsOwnCallback`**: With a staff callback and a relay pending, an error carrying the relay's id goes to the relay only.
  - `calls` equals `["relay " + {"status":"error","detail":"Inbound processing is disabled","req":"<relay>"}]` and `pendingAcks.size()` is 1.
- **`theLegacyPairingNeverAnswersARelay`** (legacy mode): A staff-shaped ack skips an older pending relay and goes to the staff callback; an error with only the relay pending answers nobody.
  - After `{"status":"ok","total_points":3}`, `calls` equals `["staff " + that ack]`; after `{"status":"error","detail":"no such player"}`, `calls` is empty and `pendingAcks.size()` is 1.
- **`anIdlessStaffShapedAckProvesTheServerDoesNotEchoIds`**: With both echo flags set (stale, as after a rollback before the next hello), an id-less `would_trigger` ack goes to the pending callback eldest first and clears the flags.
  - `calls` equals `["head " + {"status":"would_trigger","trigger":"warning"}]`; `serverEchoesReq()` is false.
- **`anEchoedAckIsAnsweredOnce`**: Routing the same echoed ack twice answers its callback once.
  - `calls` equals the single entry `["head " + {"status":"ok","total_points":3,"req":"<head>"}]`.

### `MojangApiTest`

Test: [`MojangApiTest.java`](../src/test/java/org/wynnvets/api/MojangApiTest.java) · Subject: [`MojangApi`](../src/client/java/org/wynnvets/api/MojangApi.java)

`MojangApi.getUserUUID` builds the legacy Mojang name-lookup URL that `MojangLegacyProvider` asks. The name is URL-encoded into the path, as the other lookup providers encode theirs: raw, a space or `|` made `URI.create` throw and a `#` or `?` cut the name short. Each case compares the URI's `toString()` with `https://api.mojang.com/users/profiles/minecraft/` plus the expected path segment.

- **`plainName_isUnchanged`**: An ordinary name passes through.
  - `getUserUUID("Wenweia")` ends `Wenweia`.
- **`spaceAndPipe_areEncodedInsteadOfThrowing`**: A space and a `|` are encoded.
  - `getUserUUID("Foo Bar")` ends `Foo+Bar`; `getUserUUID("Foo|")` ends `Foo%7C`.
- **`hashAndQuestionMark_stayPartOfTheName`**: `#` and `?` are encoded, so they no longer start a fragment or query.
  - `getUserUUID("Foo#Bar")` ends `Foo%23Bar`; `getUserUUID("Foo?Bar")` ends `Foo%3FBar`.

### `PendingAcksTest`

Test: [`PendingAcksTest.java`](../src/test/java/org/wynnvets/api/PendingAcksTest.java) · Subject: [`PendingAcks`](../src/client/java/org/wynnvets/api/PendingAcks.java)

`PendingAcks` holds the staff-action callbacks keyed by the request id their frame carried, in send order, each with the socket generation it was sent on and its kind. Each callback must be handed out by exactly one removal, since the path that removes an entry is the only one that answers it. The suite drives a fresh instance with no-op callbacks, registered as reads on generation 1 unless a test says otherwise.

- **`aRequestIdIsEightAlphanumericCharactersAndIdsDiffer`**: A thousand registrations each return an id matching `[A-Za-z0-9]{8}`, all different.
  - Every id matches the pattern and none repeats; `size()` equals 1000.
- **`completeHandsAnEntryOutExactlyOnce`**: `complete(req)` returns the entry with the registered callback, id, generation and kind once, then `null`.
  - For a commit registered on generation 3: the entry's `callback()` is the registered one, its `req()` the returned id, its `generation()` 3 and its `kind()` `COMMIT`; a second `complete` returns `null` and the map is empty.
- **`anUnknownIdCompletesNothing`**: `complete("zzzzzzzz")` returns `null` and leaves the registered entry.
  - `size()` equals 1.
- **`theLegacyPairingFollowsSendOrderAndSkipsWhatWasCompleted`**: With three registered and the second completed, `pollEldestStaff()` returns the first, then the third, then `null`.
- **`anEntryTakenByTheLegacyPairingCannotBeCompleted`**: After `pollEldestStaff()` takes the only entry, `complete` of its id returns `null`.
- **`drainAllEmptiesInSendOrder`**: `drainAll()` returns both entries in registration order and leaves nothing to complete.
  - The drained ids equal `[first, second]`; the map is empty and `complete(first)` returns `null`.
- **`aLostSocketFailsItsOwnAndOlderEntriesOnly`**: With entries sent on generations 1, 2 and 3, `failGeneration(2)` returns the first two in order and leaves the third.
  - The failed ids equal `[older, lost]`; `size()` is 1 and `complete(newer)` returns it.
- **`anEntryFailedByALostSocketCannotBeCompleted`**: After `failGeneration(1)` took it, `complete` returns `null` and a second `failGeneration(1)` returns an empty list.
- **`readsWaitFifteenSecondsAndCommitsFortyFive`**: `kindFor` maps `caution_check` and `check_membership` to `READ`, and `caution_add`, `warn_add`, `eject_add` and `laurels_set` to `COMMIT`; `READ.timeoutMs` is 15000, `COMMIT.timeoutMs` 45000 and `RELAY.timeoutMs` 15000.
- **`anEntrySentInEchoModeExpiresWhateverTheFlagsSayLater`**: `expire(req, echoNow)` takes an entry registered with `echoed` true even when `echoNow` is false, takes a legacy entry only when `echoNow` is true, and takes each once.
  - The echoed entry is returned with `echoNow` false; the legacy one is not (`null`, size still 1), then is with `echoNow` true, and a second `expire` returns `null`.
- **`theLegacyPairingSkipsRelays`**: With only a relay pending, `hasStaff()` is false and `pollEldestStaff()` returns `null`; once a read is registered, `hasStaff()` is true, `pollEldestStaff()` returns the read, and the relay can still be completed by its id.

### `SerializedSenderTest`

Test: [`SerializedSenderTest.java`](../src/test/java/org/wynnvets/api/SerializedSenderTest.java) · Subject: [`SerializedSender`](../src/client/java/org/wynnvets/api/SerializedSender.java)

`SerializedSender` serialises one WebSocket's text writes in submit order, because the JDK socket allows one outstanding `sendText`. The suite pins one write at a time in submit order, a failed write that does not block the next, and the in-flight bound, 64 by default. A `FakeWriter` records each text it is asked to write and returns a future the test completes by hand, standing in for `sendText`.

- **`framesGoOutInSubmitOrderOneAtATime`**: Three submits are written one at a time, each after the previous write completes.
  - After submitting `a`, `b`, `c`, `writer.written` equals `["a"]`.
  - After completing `a`'s write, it equals `["a", "b"]`, `a` completes `true`, and `b` is not done.
  - After completing the next two, it equals `["a", "b", "c"]`, and `b` and `c` complete `true`.
- **`aFailedWriteDoesNotBlockTheNextOne`**: A write that fails completes `false` and the next is still written.
  - After `a`'s write fails with `IllegalStateException("Send pending")`, `a` completes `false` and `writer.written` equals `["a", "b"]`.
  - After completing `b`'s write, `b` completes `true`.
- **`aWriterThatThrowsAtOnceCompletesFalseAndTheQueueGoesOn`**: A writer that throws instead of returning a future fails that submit only.
  - With a writer that throws for `"a"` and completes otherwise, `submit("a").join()` is false, `submit("b").join()` is true, and the writer saw `["a", "b"]`.
- **`aSubmitBeyondTheBoundCompletesFalseWithoutWriting`**: With a bound of 2, a third submit while two are queued completes `false` at once and is never written; once the queue drains there is room again.
  - `c` is done and `c.join()` is false.
  - After completing `a` and `b`, both are `true` and `writer.written` equals `["a", "b"]`.
  - A later `submit("d")` completes `true` once its write completes.
- **`aSubmitFromAResultsDependentStillWaitsItsTurn`**: A submit made from inside a completed write's result dependent still queues in order. With a writer that completes `"a"` at once and leaves the rest pending, the dependent of `submit("a")` submits `"b"`, then `"c"` is submitted.
  - The writer saw `["a", "b"]` (`"c"` waits for `"b"`); after completing `"b"`'s write it saw `["a", "b", "c"]`; `"b"` and `"c"` complete `true`.
- **`aDefaultSenderTakesSixtyFourWritesAndRefusesTheNext`**: A sender built without a bound takes 64 submits and refuses the 65th at once. No write ever completes, so the first stays in progress and the rest queue behind it; the test waits on no future that is not already done.
  - `refused` (the 65th submit, `"over"`) is done.
  - `refused.join()` is false.
  - None of the 64 earlier submits is done.
  - `writer.written` equals `["f0"]`: one write at a time, and the refused one never.

### `V1ApiManagerFramesTest`

Test: [`V1ApiManagerFramesTest.java`](../src/test/java/org/wynnvets/api/V1ApiManagerFramesTest.java) · Subject: [`V1ApiManager`](../src/client/java/org/wynnvets/api/V1ApiManager.java), `AnniWsSender`, `AnniQueryClient`, `AnniRsvpClient`, `AnniScrollspotClient`

`V1ApiManager` and the anni senders write JSON frames on the v1 inbound WebSocket. This suite pins the exact serialised text of each frame (key order included; the `unregister` retraction included, with its server-capability gate) and what each socket-checking send does when the socket is missing or disconnected: nothing is written, and the staff-action and anni clients report a not-connected outcome instead of waiting. `RecordingWsClient`, a package-private `WsClient` subclass in the test tree that `V1ApiManagerOutboundAuthTest` shares, replaces the real socket: it never connects, overrides `sendAsync` to record each frame as the real send would serialise it (`WsClient.toWire`, which keeps null members) and complete with its settable `sends` flag (`true` unless a test sets it), has a settable connected flag, and reports a settable socket `generation` (1 unless a test sets it). For the frames with a random `uuid` and a clock `timestamp` (inbound chat and `rank_change`), a `masked` helper first checks the uuid is canonical and the timestamp is a fractional-seconds double between two sampled clock readings, then replaces both so the rest of the string is compared literally; a `reqMasked` helper does the same for a staff-action frame's random `req`. `reset` removes the injected socket, clears the registration and the awaited-auth flag after each test.

Asserting helpers:

- **`assertNothingSentWhileDown`**: Run with the inbound socket down (null client, or `socket.connected` false): calls `sendRegistration`, `sendAuth` (after setting `expectingAuthAck` false), `sendQueueStatus`, `sendInbound`, `sendRankChange`, `sendTabList`, then asserts: `SessionAuthState.expectingAuthAck` is false after `sendAuth("k3y-Value_123")`; `AnniWsSender.sendAnniQuery()`, `sendAnniScrollspotSet(12, 64, -300)`, `sendAnniScrollspotSet(null, null, null)`, `sendAnniRsvp("hard")` and `sendAnniPartyObservation(List.of("Metrafish"), "Metrafish", "WC1")` each return false; `sendStaffActionFrame("caution_check", new JsonObject(), cb)` calls `cb` at once so `acks` equals `["{\"status\":\"error\",\"detail\":\"Inbound WebSocket not connected.\"}"]`; `sendStaffActionFrame("caution_check", null, null)` does not throw; `AnniQueryClient.query()` future `isDone()` is true and `join()` is null; `AnniRsvpClient.send("revoke").join()`, `AnniScrollspotClient.set(12, 64, -300).join()` and `AnniScrollspotClient.clear().join()` each equal `new Ack(false, "not connected")` (of their own client's `Ack` type); after `V1ApiManager.disconnect()`, `acks.size()` equals 1 (nothing queued) and `socket.wire` is empty.
- **`reqMasked`**: For each recorded frame in `socket.wire`: its `req` matches `[A-Za-z0-9]{8}`, and is then replaced in place by `"R"`, so key order is still compared.
- **`masked`**: For each recorded frame in `socket.wire`: its `uuid` string equals `UUID.fromString(uuid).toString()` (canonical UUID); `timestamp` is a JSON number; `timestamp` seconds (double) is between `t0/1000.0` and `t1/1000.0` inclusive; `Double.toString(seconds)` equals the timestamp's raw string (written as a double, not a whole number). Then replaces `uuid` with `"U"` and `timestamp` with 0 and returns the re-serialised frames.

Tests:

- **`registration`**: `sendRegistration(uuid, "Metrafish", "guild")` writes `{"type":"register","uuid":...,"username":"Metrafish","tier":"guild","exact_text":true}` in that key order; `exact_text` marks a client that sends exact chat text, so temporary-server skips its wrapped-URL guess for the socket.
  - After `sendRegistration("bb171c68-7080-4d02-be7b-cc2d5dcbcd82", "Metrafish", "guild")`, `socket.wire` equals the single frame `{"type":"register","uuid":"bb171c68-7080-4d02-be7b-cc2d5dcbcd82","username":"Metrafish","tier":"guild","exact_text":true}`.
- **`auth`**: `sendAuth` writes `{"type":"auth","key":...}` and marks an auth ack as awaited.
  - After `sendAuth("k3y-Value_123")`, `socket.wire` equals the single frame `{"type":"auth","key":"k3y-Value_123"}`.
  - `SessionAuthState.expectingAuthAck` is true after sending.
- **`queueStatus`**: `sendQueueStatus(true, "NA30")` and `(false, null)` write `queued` with the world, and a null world becomes the empty string.
  - After `sendQueueStatus(true, "NA30")` and `sendQueueStatus(false, null)`, `socket.wire` equals `{"type":"queue_status","queued":true,"world":"NA30"}` then `{"type":"queue_status","queued":false,"world":""}` (null world sent as empty string).
- **`inbound`**: Two `sendInbound` calls write the chat frame with a null rank sent as `""`, after masking a canonical uuid and a seconds-as-double timestamp within the sampled time window.
  - After `sendInbound("guild", "Chief", "Metrafish", "hello there")` and `sendInbound("waitlist", null, "Holidaze", "hi")`, `masked(t0, t1)` (uuid/timestamp masked, `t0`/`t1` = clock millis before/after) equals `{"uuid":"U","type":"guild","timestamp":0,"rank":"Chief","username":"Metrafish","message":"hello there"}` then `{"uuid":"U","type":"waitlist","timestamp":0,"rank":"","username":"Holidaze","message":"hi"}` (null rank sent as empty string; key order pinned).
- **`rankChange`**: `sendRankChange` writes `rank_change` with `actor`, `target`, `from_rank`, `to_rank` and `classification`, with uuid and timestamp validated and masked as for `inbound`.
  - After `sendRankChange("Metrafish", "Holidaze", "Captain", "Recruit", "mote")`, `masked(t0, t1)` equals the single frame `{"type":"rank_change","uuid":"U","timestamp":0,"actor":"Metrafish","target":"Holidaze","from_rank":"Captain","to_rank":"Recruit","classification":"mote"}`.
- **`tabList`**: `sendTabList` with two `TabListEntry` values writes a `tablist` frame whose `entries` array holds `{server, username}` objects in order.
  - After `sendTabList` with entries (`WC1`,`Metrafish`) and (`EU4`,`Holidaze`), `socket.wire` equals the single frame `{"type":"tablist","entries":[{"server":"WC1","username":"Metrafish"},{"server":"EU4","username":"Holidaze"}]}`.
- **`staffActionFrame_isSentAndItsCallbackQueued`**: `sendStaffActionFrame("caution_check", fields, cb)` writes the type followed by the fields and a request id, and does not call the callback yet. Disconnecting then drains it with the ack `{"status":"error","detail":"Connection closed before reply."}`.
  - After `sendStaffActionFrame("caution_check", fields, cb)` with `fields` = `{target_username:"Holidaze", confirm:true}`, `reqMasked()` equals the single frame `{"type":"caution_check","target_username":"Holidaze","confirm":true,"req":"R"}`.
  - `acks` (callback results) is empty right after sending, i.e. the callback has not run.
  - After `V1ApiManager.disconnect()`, `acks` equals `["{\"status\":\"error\",\"detail\":\"Connection closed before reply.\"}"]`, i.e. the queued callback is drained with the synthetic error ack.
- **`aStaffActionCallbackIsRegisteredUnderTheReqItsFrameCarries`**: The id on the wire is the key the callback waits under.
  - `pendingAcks.size()` equals 1, and `pendingAcks.complete(<the frame's req>)` returns the entry.
- **`aStaffActionFrameWithoutACallbackStillCarriesAReqAndRegistersNothing`**: A staff frame sent with a `null` callback still carries an id, so its ack is dropped as unknown instead of answering another caller.
  - `reqMasked()` equals the single frame `{"type":"caution_check","req":"R"}`, and `pendingAcks` is empty.
- **`anniQuery`**: `AnniWsSender.sendAnniQuery()` returns true and writes `{"type":"anni_query"}`.
  - `AnniWsSender.sendAnniQuery()` returns true.
  - `socket.wire` equals the single frame `{"type":"anni_query"}`.
- **`anniScrollspotSet_setAndClear`**: Setting a spot writes `scroll_spot` with `x`, `y`, `z`; clearing (all null) writes `scroll_spot` as an explicit null, because `WsClient`'s frame serialiser keeps null members.
  - `AnniWsSender.sendAnniScrollspotSet(12, 64, -300)` returns true.
  - `AnniWsSender.sendAnniScrollspotSet(null, null, null)` returns true.
  - `socket.wire` equals `{"type":"anni_scrollspot_set","scroll_spot":{"x":12,"y":64,"z":-300}}` then `{"type":"anni_scrollspot_set","scroll_spot":null}`.
- **`anniRsvp`**: `sendAnniRsvp("hard")` returns true and writes `{"type":"anni_rsvp","notice":"hard"}`.
  - `AnniWsSender.sendAnniRsvp("hard")` returns true.
  - `socket.wire` equals the single frame `{"type":"anni_rsvp","notice":"hard"}`.
- **`anniPartyObservation`**: A member list containing a null and an empty string is filtered to `["Metrafish","Holidaze"]` alongside leader and world, and all-null arguments write an empty list with empty-string leader and world.
  - `AnniWsSender.sendAnniPartyObservation(Arrays.asList("Metrafish", null, "", "Holidaze"), "Metrafish", "WC1")` returns true.
  - `AnniWsSender.sendAnniPartyObservation(null, null, null)` returns true.
  - `socket.wire` equals `{"type":"anni_party_observation","party_member_usernames":["Metrafish","Holidaze"],"leader_username":"Metrafish","world":"WC1"}` (null and empty names filtered) then `{"type":"anni_party_observation","party_member_usernames":[],"leader_username":"","world":""}`.
- **`noSocket_sendsNothing`**: With no inbound client installed, every send is a no-op, the anni senders return false, and the staff-action and anni clients complete with not-connected results.
  - With `V1ApiManager.inboundClient` null, `assertNothingSentWhileDown()` passes (see HELPER).
- **`socketNotConnected_sendsNothing`**: With a socket that reports not connected, the same set of sends and results holds and nothing is recorded on the wire.
  - With the recording socket installed but `isConnected()` false, `assertNothingSentWhileDown()` passes (see HELPER).
- **`aDisconnectBetweenCheckAndSendThrowsNothing`**: Each socket-checking send survives a `disconnect()` that lands between its check and its send, and writes on the client it checked. A `DisconnectingWsClient` runs `V1ApiManager.disconnect()` inside `isConnected()` and returns true.
  - For each of `sendRegistration`, `sendAuth`, `sendQueueStatus`, `sendInbound`, `sendRankChange`, `sendTabList` and `AnniWsSender.sendAnniQuery()` (which also returns true), with a fresh racing socket installed: the send does not throw, the racing socket recorded 1 frame, and `V1ApiManager.inboundClient` is null afterwards.
- **`aStaffActionWhoseFrameIsNotSentIsAnsweredOnceWithTheDrainError`**: A staff-action frame whose write fails has its callback taken back and answered once.
  - With `socket.sends` false, `sendStaffActionFrame("caution_check", new JsonObject(), cb)` leaves `acks` equal to `["{\"status\":\"error\",\"detail\":\"Connection closed before reply.\"}"]`.
  - `pendingAcks` is empty.
- **`aStaffActionCaughtByADisconnectIsAnsweredOnceWithTheDrainError`**: A staff-action callback that joins the queue after the drain is taken back and answered once.
  - With a racing socket installed, `sendStaffActionFrame("caution_check", new JsonObject(), cb)` leaves `acks` equal to `["{\"status\":\"error\",\"detail\":\"Connection closed before reply.\"}"]`.
  - `pendingAcks` is empty.
- **`aCallbackWhoseSocketIsLostIsAnsweredOnceWithOutcomeUnknown`**: A staff-action callback whose socket (generation 1) is then lost is answered once with the lost ack. Before, nothing answered it until the next `disconnect()`.
  - After a `caution_add` send, `acks` is empty; after `onInboundSocketLost(1)` twice, `acks` equals `["{\"status\":\"error\",\"detail\":\"Connection lost before reply.\",\"outcome_unknown\":\"connection lost\"}"]` and `pendingAcks` is empty.
- **`aCallbackSentOnTheNextSocketSurvivesTheOldOnesLoss`**: Sent with the socket reporting generation 2, the callback is untouched by `onInboundSocketLost(1)`.
  - `acks` is empty and `pendingAcks.size()` equals 1.
- **`aLostSocketClearsTheEchoedAckFlagAndTheAwaitedAuthButNotTheHelloFlag`**: With all three set, `onInboundSocketLost(1)` leaves `helloEchoesReq` true and clears `ackEchoedReq` and `SessionAuthState.expectingAuthAck`.
- **`aDeadlineIsEnforcedOnlyOnceTheServerEchoesIds`**: `expire(req)` leaves the callback waiting while neither echo flag is set, then, with `helloEchoesReq` set, answers it once with the timeout ack.
  - After the first `expire`, `acks` is empty and `pendingAcks.size()` is 1.
  - After two more with the flag set, `acks` equals `["{\"status\":\"error\",\"detail\":\"No reply from the vets server.\",\"outcome_unknown\":\"no reply\"}"]` and `pendingAcks` is empty.
- **`aCallbackSentInEchoModeKeepsItsDeadlineAfterTheFlagsDrop`**: Sent with `helloEchoesReq` set, the callback is still answered by `expire(req)` after the flag drops (a server rollback).
  - `acks` equals the single timeout ack.
- **`aRelayCarriesAReqAndRegistersItsCallbackOnlyOnceTheServerEchoesIds`**: With `helloEchoesReq` set, `sendInbound("waitlist", "Waitlist", "Holidaze", "hi", cb)` writes the chat frame with a trailing `req` and registers a relay entry under it.
  - The `req` matches `[A-Za-z0-9]{8}`; `pendingAcks.complete(req)` returns an entry of kind `RELAY`; with the req replaced by `R`, `masked(t0, t1)` equals `{"uuid":"U","type":"waitlist","timestamp":0,"rank":"Waitlist","username":"Holidaze","message":"hi","req":"R"}`.
- **`againstAServerThatDoesNotEchoARelayCarriesNoReqAndHearsOnlyAFailedWrite`**: Without echo the frame has no `req`, nothing is registered and the callback is not called; a failed write answers it once with the drain error.
  - The frame contains no `"req"`, `acks` is empty and `pendingAcks` is empty; with `socket.sends` false, a second relay's callback got `["{\"status\":\"error\",\"detail\":\"Connection closed before reply.\"}"]`.
- **`aForwardWithoutACallbackNeverCarriesAReq`**: Even with `helloEchoesReq` set, the 4-argument `sendInbound` (guild forwards) writes no `req`.
- **`aRelayWithTheSocketDownIsAnsweredAtOnce`**: With no inbound client, the relay's callback gets `{"status":"error","detail":"Inbound WebSocket not connected."}` at once.
- **`aRelayWhoseWriteFailsIsAnsweredOnceAndADisconnectLeavesARelayQuiet`**: In echo mode a failed write answers the relay once with the drain error and leaves nothing pending; a relay still pending at `disconnect()` gets the outcome-unknown lost ack, not the drain error.
  - First callback: `["{\"status\":\"error\",\"detail\":\"Connection closed before reply.\"}"]`; second, after `disconnect()`: the lost ack (`Connection lost before reply.`, `outcome_unknown` `connection lost`).
- **`unregister_withTheCapabilityAndAConnectionWritesTheFrameAndClearsTheCache`**: With a cached registration, a connected socket and `serverSupportsUnregister`, the retraction writes the frame and drops the cache.
  - After `sendRegistration(uuid, "Metrafish", "waitlist")` (its frame forgotten), `registeredTier()` equals `"waitlist"`.
  - After `sendUnregistration("left")`, `socket.wire` equals the single frame `{"type":"unregister"}` and `registeredTier()` is null.
- **`unregister_withoutTheCapabilityWritesNothingButClearsTheCache`**: Against a server that did not advertise `unregister`, no frame is sent (an old server would answer an unknown type with a request-less error), but the cache is cleared so a reconnect does not re-register.
  - With `serverSupportsUnregister` false, `sendUnregistration("left")` leaves `socket.wire` empty and `registeredTier()` null.
- **`unregister_withNoCachedRegistrationWritesNothing`**: Nothing cached, nothing sent.
  - With the capability and a connection but no registration, `sendUnregistration("left")` leaves `socket.wire` empty.
- **`unregister_withTheSocketDownClearsTheCache`**: With the socket down the cache is still cleared.
  - With `socket.connected` false, `sendUnregistration("auth")` leaves `socket.wire` empty and `registeredTier()` null.
- **`unregister_aSecondCallAfterTheCacheIsClearedWritesNothing`**: The cache is cleared first, so a repeated retraction is a no-op.
  - After one `sendUnregistration("left")`, a second `sendUnregistration("joined")` writes nothing.
- **`serverInfoAdvertisesUnregisterOnlyWithTheKeyTrue`**: `offersUnregister` is true only for a boolean `true`.
  - `offersUnregister({"type":"server_info","unregister":true})` is true; a hello without the key, with `false`, with JSON null and with the string `"true"` is false.
- **`aServerInfoHelloRecordsTheUnregisterCapabilityAndDisconnectClearsIt`**: The outbound hello sets `serverSupportsUnregister`, a hello without the key clears it, and `disconnect()` resets it.
  - `handleOutboundFrame` of a hello with `unregister: true` sets it; of a hello without the key, clears it; `disconnect()` after setting it clears it.

### `V1ApiManagerOutboundAuthTest`

Test: [`V1ApiManagerOutboundAuthTest.java`](../src/test/java/org/wynnvets/api/V1ApiManagerOutboundAuthTest.java) · Subject: [`V1ApiManager`](../src/client/java/org/wynnvets/api/V1ApiManager.java), [`OutboundAckRouter`](../src/client/java/org/wynnvets/api/OutboundAckRouter.java)

The outbound socket authenticates only after a `server_info` offering the all-tiers receive map (`chat_tiers: "all"`) and an inbound ack confirming a member tier, never with `expectingAuthAck` set, and its untyped ack goes to `OutboundAckRouter` without reaching the outbound listeners or `SessionAuthState`. The shared `RecordingWsClient` (described under `V1ApiManagerFramesTest`) stands in for the outbound socket, with its send outcome and socket number left at their defaults. No test reads the stored key: sends go through `sendOutboundAuth(key)`, and every frame routed through `handleOutboundFrame` leaves one of the two flags unset. No test routes a transient error ack, whose retry needs the Wynntils tick scheduler. A `@BeforeEach` replaces `OutboundAckRouter.onAuthenticated` (which clears the staff overlay and starts an HTTP fetch) with a counter, and `reset` restores it, calls `V1ApiManager.disconnect()` and clears `expectingAuthAck` and `confirmedStaff`.

- **`sendsTheAuthFrameWhenOfferedAndAMemberTier`**: With both flags set, `sendOutboundAuth` writes the auth frame on the outbound socket and does not mark an inbound auth ack as awaited.
  - `socket.wire` equals the single frame `{"type":"auth","key":"kkk…"}` (43 `k`s).
  - `SessionAuthState.expectingAuthAck` is false.
- **`sendsNothingWithoutTheAllTiersOffer`**: With `outboundAuthOffered` false, `sendOutboundAuth(KEY)` writes nothing.
  - `socket.wire` is empty.
- **`sendsNothingForANonMemberTier`**: With `inboundMemberTier` false, `sendOutboundAuth(KEY)` writes nothing.
  - `socket.wire` is empty.
- **`sendsNothingWithoutAKeyOrASocket`**: An empty key, a null key, or a socket reporting not connected writes nothing.
  - After `sendOutboundAuth("")`, `sendOutboundAuth(null)` and, with `socket.connected` false, `sendOutboundAuth(KEY)`, `socket.wire` is empty.
- **`memberTiersAreMemberWaitlistAndHonourary`**: `isMemberTier` is true for the three tiers with a chat channel only.
  - `isMemberTier` is true for `"member"`, `"waitlist"` and `"honourary"`.
  - It is false for `"other"`, `"guild"` (a `ws_tier`, not a tier), `""` and `null`.
- **`anInboundAuthOkRecordsTheTierAndAFailureClearsIt`**: `onInboundAuthOk` records whether the tier is a member tier, and `onInboundAuthFailed` clears it.
  - After `onInboundAuthOk("waitlist")`, `inboundMemberTier` is true.
  - After `onInboundAuthOk("other")`, it is false.
  - After `onInboundAuthOk("member")` then `onInboundAuthFailed("auth rejected: revoked")`, it is false.
  - `socket.wire` is empty (never offered, so nothing is sent).
- **`connectStateIsClearedByDisconnect`**: `disconnect()` clears the three flags.
  - `outboundAuthOffered`, `inboundMemberTier` and `outboundAuthenticated` are all false after it.
- **`aNonMemberTierLogsAnAuthenticatedOutboundSocketOut`**: With an outbound session, an ok inbound ack of tier `other` sends the empty-key logout.
  - `socket.wire` equals the single frame `{"type":"auth","key":""}`, and `outboundAuthenticated` is false.
- **`aVerdictOnTheKeyLogsItOutButATransientFailureDoesNot`**: A transient inbound failure keeps the outbound session; a verdict on the key ends it.
  - After `onInboundAuthFailed("auth rejected: introspection unavailable: timed out")`, `socket.wire` is empty.
  - After `onInboundAuthFailed("auth rejected: revoked")`, it equals the single logout frame.
- **`nothingIsLoggedOutWithoutAnOutboundSession`**: With no outbound session, neither a non-member ack nor a failure sends anything.
  - `socket.wire` is empty.
- **`theLogoutsErrorAckIsNeitherAWarningNorARetry`**: The error ack that answers the logout spends no retry and leaves no session.
  - After `endOutboundSession()` and `{"status":"error","detail":"auth rejected: empty key"}`, `OutboundAckRouter.retryUsed()` and `outboundAuthenticated` are false.
- **`anOkAckWithAChatChannelMarksTheSessionAndOneWithoutDoesNot`**: `outboundAuthenticated` follows the ok ack's `ws_tier`.
  - True after `{"status":"ok","tier":"member","ws_tier":"guild"}`; false after `{"status":"ok","tier":"other","ws_tier":null}`.
- **`aLostOutboundSocketDropsTheOfferAndTheSessionButNotTheInboundCapabilities`**: `onOutboundSocketLost(1)` clears `outboundAuthOffered` and `outboundAuthenticated`, so a reconnected socket authenticates once its own hello offers the map, and leaves `inboundMemberTier`, `helloEchoesReq` and `serverSupportsUnregister` set.
- **`serverInfoOffersTheMapOnlyForChatTiersAll`**: `offersAllChatTiers` is true only for `chat_tiers` equal to `"all"`.
  - True for `{"type":"server_info","chat_tiers":"all"}`.
  - False for a `server_info` without the key, for `"chat_tiers":"tiered"` and for `"chat_tiers":null`.
- **`aServerInfoHelloRecordsTheOffer`**: `handleOutboundFrame` records the offer from each hello, so an older server's hello withdraws it.
  - After `{"type":"server_info","unauth_enabled":true,"chat_tiers":"all"}`, `outboundAuthOffered` is true.
  - After `{"type":"server_info","unauth_enabled":true}`, it is false.
  - `socket.wire` is empty (no member tier, so nothing is sent).
- **`aServerInfoHelloRecordsWhetherTheServerEchoesRequestIds`**: `helloEchoesReq` follows each hello's `req_echo`, which counts only as the JSON boolean `true`.
  - True after `{"type":"server_info","req_echo":true}`; false after `"req_echo":"yes"`; false after a hello without the key that follows a `true` one.
- **`theEchoFlagsAreClearedByDisconnect`**: With both echo flags set, `disconnect()` leaves `serverEchoesReq()` false.
- **`anUntypedAckGoesToTheOutboundRouterNotTheListenersOrTheInboundState`**: An ok and an error status frame on the outbound socket reach no outbound listener and change no inbound auth state, and a verdict on the key spends no retry.
  - After routing `{"status":"ok","tier":"member","ws_tier":"guild","is_staff":true,"staff_rank":"chief"}` and `{"status":"error","detail":"auth rejected: revoked"}`, the counting listener heard 0 frames.
  - `SessionAuthState.confirmedStaff` and `expectingAuthAck` are false.
  - `OutboundAckRouter.retryUsed()` is false.
  - The stubbed `onAuthenticated` ran once (the ok ack, not the error).
- **`aNamelessStaffOfflineReachesThePollerByUuid`**: A `staff_online` frame feeds the overlay, and a `staff_offline` with a null username clears it through its uuid.
  - After `{"type":"staff_online","uuid":"bb171c68-…","username":"Metrafish","rank":"chief"}`, `StaffRanksPoller.confirmedRankFor("Metrafish")` equals `Optional.of("chief")`.
  - After `{"type":"staff_offline","uuid":"bb171c68-…","username":null}`, it equals `Optional.empty()`.
- **`disconnectClearsTheStaffOverlay`**: `disconnect()` empties the overlay.
  - After `applyLiveStaffEvent("Metrafish", null, "chief", true)` and `disconnect()`, `confirmedRankFor("Metrafish")` equals `Optional.empty()`.
- **`aChatFrameStillReachesTheListeners`**: A typed chat frame still fans out to the outbound listeners.
  - After `{"type":"waitlist","username":"A","message":"hi"}`, the counting listener heard 1 frame.
- **`onlyAnIntrospectionFailureIsTransient`**: `OutboundAckRouter.isTransient` matches only the introspection prefix.
  - True for `"auth rejected: introspection unavailable: timed out"`.
  - False for `"auth rejected: revoked"` and for `null`.
- **`theRetryIsDroppedAfterAReset`**: A body fenced at the current generation runs; one fenced before a `reset()` does not.
  - After running a body fenced at `generation()`, then fencing a second at `generation()`, calling `reset()` and running it, the counter equals 1.

### `WsClientLossTest`

Test: [`WsClientLossTest.java`](../src/test/java/org/wynnvets/api/WsClientLossTest.java) · Subject: [`WsClient`](../src/client/java/org/wynnvets/api/WsClient.java)

`WsClient` reports a lost socket, with that socket's generation, to the loss hook `V1ApiManager` uses to fail the acks still waiting on it. The suite installs `StubSocket`s, a `java.net.http.WebSocket` that does nothing, records `abort()` and reports its input closed only when a test sets `inputClosed`, through `installSocket`, the success branch of a real handshake, and calls the listener methods directly. The client points at `ws://127.0.0.1:1/` and is closed after each test, which cancels any reconnect a test scheduled. A recording hook collects the reported generations, a counting on-connect callback counts the callbacks, and `reconnectsScheduled()` counts the reconnects the client scheduled.

- **`eachInstalledSocketGetsTheNextGeneration`**: `generation()` is 0 before any socket and 1 after the first install, and the client then reports connected.
- **`theCurrentSocketClosingIsReportedOnceWithItsGeneration`**: Two `onClose` calls for the installed socket report generation 1 once, and the client is no longer connected.
  - The hook heard `[1]`, and `reconnectsScheduled()` is 1.
- **`theCurrentSocketFailingIsReportedWithItsGeneration`**: `onError` for the installed socket reports generation 1 and aborts it.
  - The hook heard `[1]`; the stub was aborted.
- **`aFrameTheHandlerThrowsOnDoesNotEndTheConnection`**: The handler reads a frame's `type` as text and then throws, for three frames, the second with a list for its `type`.
  - The handler saw `a` and `d`: the second frame threw as it was read.
  - The client is connected.
  - The stub was not aborted.
- **`aFrameOverTheLimitIsDroppedAndTheNextOneIsNot`**: A frame in three parts that passes `MAX_TEXT_CHARS` in its second, then one in two parts.
  - The handler saw `next` alone: not the long frame, nor its last part, which is JSON by itself.
- **`aFrameLostWithItsSocketDoesNotReachTheNextOnes`**: A socket lost with half a frame read, and one lost within a frame over the limit, each followed by a socket with one frame. `onOpen` is called for each, as the JDK does.
  - The handler saw `hello` twice.
- **`aReplacedSocketIsAbortedAndReportedAndItsLateCloseIsNot`**: Installing a second socket aborts the first and reports generation 1; the first one's late `onClose` and `onError` report nothing and leave the second installed: that late close must not schedule a reconnect, whose install would abort the healthy socket.
  - After both installs: the first stub was aborted and the hook heard `[1]`.
  - After the late events: the hook still heard only `[1]`, the client is connected, `generation()` is 2 and no reconnect was scheduled.
- **`aSocketThatClosesBeforeItIsInstalledIsNotInstalled`**: An `onClose` (1012) delivered before `installSocket` for the same stub leaves it uninstalled: the JDK can deliver the close first, when it schedules no reconnect, so the install must not leave the dead socket installed for the session.
  - No reconnect after the close alone; after the install the client is not connected, the stub was aborted, `generation()` is still 0, the hook heard `[0]` (no socket was current, so what the dead socket's frames set is cleared), exactly one reconnect was scheduled and the on-connect callback did not run.
- **`aDeadSocketBesideALiveOneLeavesTheLiveOneAlone`**: With a live socket installed, installing a stub whose input is closed leaves the live one installed and reports nothing.
  - The client is connected, the hook heard nothing and `generation()` is 1.
- **`aSocketWhoseInputAlreadyClosedIsNotInstalled`**: A stub whose input reports closed is not installed by `installSocket`.
  - The client is not connected, the stub was aborted, one reconnect was scheduled and the on-connect callback did not run.
- **`closingTheClientReportsNothing`**: After `close()`, an `onClose` for the socket it took reports nothing.
  - The hook heard nothing.

## `org.wynnvets.chat`

### `BannedCharsTest`

Test: [`BannedCharsTest.java`](../src/test/java/org/wynnvets/chat/BannedCharsTest.java) · Subject: [`BannedChars`](../src/client/java/org/wynnvets/chat/BannedChars.java)

`BannedChars` strips characters that must not reach the screen from player-typed text: a hard set (U+00C1, U+E07E, U+E080, U+E086) that breaks the client, and a soft set (section sign, rank icons, banner pieces, negative-width spaces, pill letters) that spoofs Wynncraft badges. The suite pins which characters each strip removes, that neighbouring characters survive, and that text with nothing to strip is returned as the same instance. Every fixture is written as numeric escapes because a rendered private-use character can be lost silently.

- **`stripHard_removesEachHardCharAndKeepsNeighbours`**: Each of the four hard characters, placed between `ok` and `ok`, is removed to give `okok`, and a string of only hard characters strips to empty.
  - For each `c` in `HARD` (U+00C1, U+E07E, U+E080, U+E086): `stripHard("ok" + c + "ok")` equals `"okok"`.
  - `stripHard(HARD)` equals `""`.
- **`stripHard_keepsTheSoftSet`**: A sample with one character from each soft range or point passes through `stripHard` unchanged.
  - `stripHard(SOFT_SAMPLE)` equals `SOFT_SAMPLE`, where `SOFT_SAMPLE` is 17 code points: U+00A7, U+E014, U+E025, U+E00E, U+E011, U+E070, U+E07A, U+E085, U+E000, U+E012, U+E071, U+E07F, U+E087, U+E088, U+2064, U+E040, U+E06F.
- **`stripAll_removesBothSets`**: `stripAll` removes the hard set and the whole soft sample together, and each soft character individually between `ok` and `ok` gives `okok`.
  - `stripAll("a" + HARD + SOFT_SAMPLE + "b")` equals `"ab"`.
  - For each `c` in `SOFT_SAMPLE` (its 17 code points): `stripAll("ok" + c + "ok")` equals `"okok"`.
- **`stripAll_keepsTheGapsBetweenSoftRanges`**: Code points just outside the soft ranges (U+E001, U+E002, U+E003, U+E006, U+E00D, U+E013, U+E026, U+E03F, U+E072, and the spoiler codec's U+F600, U+F601, U+F6C3) are kept by `stripAll`.
  - `stripAll(kept)` equals `kept`, where `kept` is 12 code points: U+E001, U+E002, U+E003, U+E006, U+E00D, U+E013, U+E026, U+E03F, U+E072, U+F600, U+F601, U+F6C3.
- **`cleanText_returnsTheSameInstance`**: `"hello, world"` is returned by identity from both `stripHard` and `stripAll`.
  - `stripHard(clean)` is the same instance as `clean`, where `clean` is `"hello, world"`.
  - `stripAll(clean)` is the same instance as `clean`.
- **`nullAndEmpty_passThrough`**: Both strips return null for null, and `stripAll("")` returns the empty string.
  - `stripHard(null)` is null.
  - `stripAll(null)` is null.
  - `stripAll("")` equals `""`.

### `ChatHookGateTest`

Test: [`ChatHookGateTest.java`](../src/test/java/org/wynnvets/chat/ChatHookGateTest.java) · Subject: [`ChatHookGate`](../src/client/java/org/wynnvets/chat/ChatHookGate.java)

`ChatHookGate` lets `ChatLogMixin` run once per chat line instead of once per `ChatComponent` (Wynntils' Chat Tabs re-add each line to every matching tab's own component). The suite pins `isPrimary`, the package-private identity check: the HUD component passes, any other component does not, and a missing HUD component fails open. `shouldRun` reads `McUtils.mc().gui`, which has no client under JUnit, so it and the mixin wiring are verified in game through the `chat hook:` debug lines.

- **`isPrimary_sameInstance_true`**: A component compared with itself is primary.
  - `ChatHookGate.isPrimary(hud, hud)` is true, where `hud` is a fresh `Object`.
- **`isPrimary_differentInstance_false`**: A tab component compared with the HUD component is not primary.
  - `ChatHookGate.isPrimary(tab, hud)` is false, where `tab` and `hud` are two fresh `Object`s.
- **`isPrimary_equalButDistinctInstances_false`**: Two distinct but `equals` instances are not primary; the check is identity.
  - `ChatHookGate.isPrimary(tab, hud)` is false, where `tab` and `hud` are two `new String("same")` instances.
- **`isPrimary_nullPrimary_failsOpen`**: With no HUD component to compare against, every component is primary.
  - `ChatHookGate.isPrimary(new Object(), null)` is true.

### `ClickSafetyTest`

Test: [`ClickSafetyTest.java`](../src/test/java/org/wynnvets/chat/ClickSafetyTest.java) · Subject: [`ClickSafety`](../src/client/java/org/wynnvets/chat/ClickSafety.java)

`ClickSafety.withoutActions` copies a component a server sent, keeping only the clicks that offer something. The suite pins what becomes of each kind of click, that one is found wherever it sits in the tree, and that the rest of a style survives.

- **`clicksThatOnlyOfferAreKept`**: A link, a filled chat box and a copy to the clipboard are left as they are.
  - For `OpenUrl("https://www.wynnvets.org/")`, `SuggestCommand("/wv extras sudoku")` and `CopyToClipboard("345 45 -1315")`: the click left on the copy's one part equals it. (`left(click)` also asserts that the copy's text is `"x"`.)
- **`aCommandToRunBecomesOneToSend`**: A run-command fills the chat box instead, with its slash, which Minecraft does not need to run it.
  - `RunCommand("/gu leave")` becomes `SuggestCommand("/gu leave")`.
  - `RunCommand("gu leave")` becomes `SuggestCommand("/gu leave")`.
- **`anyOtherClickIsDropped`**: A click of another kind, and none at all, leave none.
  - `ChangePage(2)` leaves null.
  - No click leaves null.
- **`aClickIsFoundOnAParentAChildAndAnArgument`**: A run-command on a parent, inherited by a child, and on an argument of a translatable child.
  - The copy's text is `"parent child argument here"`.
  - For each of the copy's parts, its click equals `SuggestCommand("/a")`.
- **`theRestOfAStyleIsKept`**: Colour, italic and hover come through, inherited by a child.
  - For each of the copy's parts, its style equals the parent's.
  - The copy has 2 parts.

### `GuildChatLineTest`

Test: [`GuildChatLineTest.java`](../src/test/java/org/wynnvets/chat/GuildChatLineTest.java) · Subject: [`GuildChatLine`](../src/client/java/org/wynnvets/chat/GuildChatLine.java)

`GuildChatLine` splits a guild chat line of the form `<rank glyphs> <display name>: <body>` into rank indicator, display name and body, through two entry points: `parse` (name and trimmed body, null-safe) and `parseServerLine` (name, rank indicator and a body offset into the original string). The suite pins the header scan both share (name is the trimmed text between the last custom glyph and the first colon), that `parse` rejects null and both reject empty input, then the three cells where the two parsers deliberately differ: return shape, rank-indicator retention, and whitespace skipping before the body. What `parseServerLine` does with null is not pinned: its two callers never pass it. The fixtures use a private-use rank glyph, an unassigned code point in plane 13 (counts as a glyph), a BMP unassigned code point (does not) and a Unicode 17 emoji (does not), and the file ties the glyph bound to `PillCodecTest`'s predicate test.

- **`bothReadTheNameBetweenTheLastGlyphAndTheColon`**: For a glyph, space, `Metrafish: hello there` line, `parse` gives username `Metrafish` and message `hello there`, and `parseServerLine` also gives username `Metrafish`.
  - `shared`, the result of `GuildChatLine.parse(line)` with `line` = `PUA + " Metrafish: hello there"` (`PUA` is U+E062, a private-use rank glyph), is not null.
  - `shared.username()` equals `"Metrafish"`.
  - `shared.message()` equals `"hello there"`.
  - `server`, the result of `GuildChatLine.parseServerLine(line)` for the same `line`, is not null.
  - `server.username()` equals `"Metrafish"`.
- **`theNameMayContainSpaces`**: A display name such as `Salted/Some Nickname` is returned whole by `parse`.
  - `shared` = `GuildChatLine.parse(PUA + " Salted/Some Nickname: hi")` is not null.
  - `shared.username()` equals `"Salted/Some Nickname"` (spaces inside the name are kept).
- **`theScanTakesTheLastGlyphNotTheFirst`**: With a glyph, `junk`, a second glyph, then `Metrafish: hi`, only the text after the final glyph is the name.
  - `shared` = `GuildChatLine.parse(PUA + "junk" + PUA + " Metrafish: hi")` is not null.
  - `shared.username()` equals `"Metrafish"` (the name starts after the last glyph, not the first).
- **`unassignedCountsAsAGlyphOnlyInWynncraftsPlanes`**: A leading U+D0002 yields username `Metrafish`, while a leading unassigned BMP character (U+0378) or the Unicode 17 emoji U+1FA8A makes `parse` return null.
  - `viaSupplementary` = `GuildChatLine.parse(SUPPLEMENTARY_UNASSIGNED + " Metrafish: hi")` is not null; `SUPPLEMENTARY_UNASSIGNED` is U+D0002, unassigned, in plane 13.
  - `viaSupplementary.username()` equals `"Metrafish"`.
  - `GuildChatLine.parse(BMP_UNASSIGNED + " Metrafish: hi")` is null; `BMP_UNASSIGNED` is U+0378, unassigned but inside the BMP, so it is not a rank glyph and no glyph precedes the colon.
  - `GuildChatLine.parse(NEWER_EMOJI + " Metrafish: hi")` is null; `NEWER_EMOJI` is U+1FA8A, a Unicode 17 emoji that a JDK predating it calls unassigned, so it is text and no glyph precedes the colon.
- **`aLineWithNoGlyphBeforeTheColonIsRejected`**: `Metrafish: hi` returns null from both parsers.
  - `GuildChatLine.parse("Metrafish: hi")` is null.
  - `GuildChatLine.parseServerLine("Metrafish: hi")` is null.
- **`aGlyphAfterTheColonDoesNotCount`**: A glyph that appears only after the colon is ignored, so `parse` returns null.
  - `GuildChatLine.parse("Metrafish: " + PUA + " hi")` is null (the only glyph is after the colon).
- **`missingOrLeadingColonIsRejected`**: A line with no colon returns null from both parsers, and a line with a colon at index 0 returns null from `parse`.
  - `GuildChatLine.parse(PUA + " Metrafish hi")` is null (no colon in the line).
  - `GuildChatLine.parse(": " + PUA + " Metrafish")` is null (the colon is at index 0).
  - `GuildChatLine.parseServerLine(PUA + " Metrafish hi")` is null (no colon).
- **`aGlyphEndingExactlyAtTheColonLeavesNoRoomForAName`**: A glyph immediately followed by the colon returns null from both parsers.
  - `GuildChatLine.parse(PUA + ": hi")` is null (the glyph ends at the colon, so there is no name).
  - `GuildChatLine.parseServerLine(PUA + ": hi")` is null.
- **`aWhitespaceOnlyNameIsRejected`**: A name made only of spaces between the glyph and colon returns null from both parsers.
  - `GuildChatLine.parse(PUA + "   : hi")` (three spaces between the glyph and the colon) is null, because the name trims to empty.
  - `GuildChatLine.parseServerLine(PUA + "   : hi")` (same input) is null.
- **`theNameIsTrimmedOnBothSides`**: A name surrounded by spaces and tabs comes back as `Metrafish` from both parsers.
  - `shared` = `GuildChatLine.parse(PUA + " \t Metrafish \t : hi")` is not null.
  - `shared.username()` equals `"Metrafish"`.
  - `server` = `GuildChatLine.parseServerLine(PUA + " \t Metrafish \t : hi")` is not null.
  - `server.username()` equals `"Metrafish"` (same trimming as `parse`).
- **`nullIsRejectedByParse`**: `parse(null)` returns null, as its parameter documentation says.
  - `GuildChatLine.parse(null)` is null.
- **`emptyInputIsRejectedByBothButByDifferentRoutes`**: The empty string returns null from both parsers.
  - `GuildChatLine.parse("")` is null.
  - `GuildChatLine.parseServerLine("")` is null.
- **`parseServerLineReturnsAnIndexAndKeepsTheRankIndicator`**: `parseServerLine` returns the rank indicator (the glyph) and a `bodyCharStart` offset whose substring is `hello`, while `parse` returns the message string `hello`.
  - `server` = `GuildChatLine.parseServerLine(line)` with `line` = `PUA + " Metrafish: hello"` is not null.
  - `server.rankIndicator()` equals `PUA` (everything up to and including the last glyph, here the single U+E062).
  - `line.substring(server.bodyCharStart())` equals `"hello"` (the body is an offset into `line`).
  - `shared` = `GuildChatLine.parse(line)` for the same `line` is not null.
  - `shared.message()` equals `"hello"`.
- **`bodyOffsetDivergesWhenTheCharacterAfterTheColonIsNotASpace`**: For a body of newline, space, `hello`, `parse` trims to `hello`, but the `parseServerLine` offset stops at the newline and the remainder is newline, space, `hello`. This is the case that guards against merging the two parsers.
  - `shared` = `GuildChatLine.parse(line)` with `line` = `PUA + " Metrafish: \n hello"` (a space, a newline, a space, then `hello` after the colon) is not null.
  - `shared.message()` equals `"hello"` (`trim()` removes the leading space, newline and space).
  - `server` = `GuildChatLine.parseServerLine(line)` for the same `line` is not null.
  - `line.substring(server.bodyCharStart())` equals `"\n hello"`: `parseServerLine` skips only literal spaces, so it stops at the newline and keeps it.
- **`bodyOffsetAlsoDivergesOnATab`**: A tab after the colon is trimmed by `parse` but kept in the `parseServerLine` remainder (`\thello`).
  - `shared` = `GuildChatLine.parse(line)` with `line` = `PUA + " Metrafish:\thello"` is not null.
  - `shared.message()` equals `"hello"`.
  - `server` = `GuildChatLine.parseServerLine(line)` for the same `line` is not null.
  - `line.substring(server.bodyCharStart())` equals `"\thello"` (the tab is not skipped).
- **`parseAlsoTrimsTheTrailingEndOfTheBodyAndAnIndexCannot`**: `parse` trims trailing spaces from the body, while the `parseServerLine` remainder keeps them (`hello` plus three spaces).
  - `shared` = `GuildChatLine.parse(line)` with `line` = `PUA + " Metrafish: hello   "` (three trailing spaces) is not null.
  - `shared.message()` equals `"hello"` (trailing spaces trimmed).
  - `server` = `GuildChatLine.parseServerLine(line)` for the same `line` is not null.
  - `line.substring(server.bodyCharStart())` equals `"hello   "` (trailing spaces kept).
- **`anEmptyBodyIsAnEmptyStringNotNull`**: With only spaces after the colon, `parse` returns an empty message (not null) and `parseServerLine`'s `bodyCharStart` equals the line length.
  - `shared` = `GuildChatLine.parse(PUA + " Metrafish:   ")` (three spaces after the colon) is not null.
  - `shared.message()` equals `""`.
  - `server` = `GuildChatLine.parseServerLine(line)` with `line` = `PUA + " Metrafish:   "` is not null.
  - `server.bodyCharStart()` equals `line.length()` (the space skip stops at the end of the string).

### `GuildLineBodyTest`

Test: [`GuildLineBodyTest.java`](../src/test/java/org/wynnvets/chat/GuildLineBodyTest.java) · Subject: [`GuildLineBody`](../src/client/java/org/wynnvets/chat/GuildLineBody.java)

`GuildLineBody.baseStyle` is the style `GuildEmoteRewriter` draws a rebuilt native body in. The body keeps the server's colour only when its plain fragments agree on one: by the time a rewriter sees a native line, Wynntils' mention highlighting has split the player's name out in its own colour, and taking that colour would paint the whole body. Each line is a dark aqua `Rank Name: ` header and the body after it, cut at the header's length, with a white fallback so the fallback is told apart from the aqua body.

- **`aHeader_endsInOneSpace_evenWhenTheServerWrappedTheLineAfterIt`**: `GuildLineBody.header` gives `Rank Name: ` both for a line with the space and for `Rank Name:` followed by a line break, where the wrap stood for it and the body's rebuild strips it.
- **`aBodyInOneStyle_keepsIt`**: An aqua `hello there` gives the aqua style.
- **`aBodyWynntilsSplitForAMention_fallsBack_ratherThanTakingTheMentionColour`**: A yellow `Steve` then an aqua ` did you see this` gives the fallback.
- **`anInteractiveFragment_suchAsAnItemShare_doesNotCount`**: Aqua `look at `, a light purple `[Item]` with a hover, and aqua ` nice` give the aqua style.
- **`blankFragmentsDoNotCount`**: An unstyled space then an aqua `hello` gives the aqua style.
- **`aBodyWithNoPlainFragment_fallsBack`**: A header alone gives the fallback.

### `LegacyTextParserTest`

Test: [`LegacyTextParserTest.java`](../src/test/java/org/wynnvets/chat/LegacyTextParserTest.java) · Subject: [`LegacyTextParser`](../src/client/java/org/wynnvets/chat/LegacyTextParser.java)

`LegacyTextParser.literalWithUrls` builds a chat `Component` from text with legacy section-sign (`§`) colour and format codes, turning URLs into clickable links that carry the accumulated style. The suite pins how each code changes the running style, how an unknown, upper-case or trailing code behaves, and how `§r` resets to the base style. Each expected value is a golden `Component.toString()` string in Minecraft's own form, so a Minecraft update that changes that format needs the goldens regenerated. Every input is codes plus a URL only, because plain text goes through the spoiler formatter, which needs `VetsConfig` and cannot initialise in a test.

- **`literalWithUrls_empty_isAnEmptyComponent`**: An empty string with an empty base style renders as `empty`.
  - `parse("", Style.EMPTY)`, which is `LegacyTextParser.literalWithUrls("", Style.EMPTY).toString()`, equals `"empty"`.
- **`literalWithUrls_eachColourCode_setsItsColour`**: Codes `0` to `f` before a URL each give the matching named colour (black through white) on the linked URL literal.
  - For each index `i` of `"0123456789abcdef"` (sixteen colour codes), `parse("§" + code + URL, Style.EMPTY)` equals `linked("color=" + name)`, where `URL` is `"https://wynnvets.org/"` and `linked` builds the golden for the URL alone with a click event `OpenUrl[uri=https://wynnvets.org/]` and the given style prefix. The pairs are 0 black, 1 dark_blue, 2 dark_green, 3 dark_aqua, 4 dark_red, 5 dark_purple, 6 gold, 7 gray, 8 dark_gray, 9 blue, a green, b aqua, c red, d light_purple, e yellow, f white.
- **`literalWithUrls_eachFormatCode_setsItsFlag`**: Codes `k`, `l`, `m`, `n`, `o` give obfuscated, bold, strikethrough, underlined and italic respectively, and `§a§l` accumulates to green plus bold.
  - For each index `i` of `"klmno"`, `parse("§" + code + URL, Style.EMPTY)` equals `linked(flag)`. The pairs are k obfuscated, l bold, m strikethrough, n underlined, o italic.
  - `parse("§a§l" + URL, Style.EMPTY)` (codes `a` then `l`, then the URL) equals `linked("color=green,bold")`: the format code adds to the colour already set.
- **`literalWithUrls_unknownCode_isDroppedAndKeepsTheStyle`**: `§z` before a URL leaves the style empty, and `§a§z` keeps green, so an unknown code is dropped and does not reset to the base style.
  - `parse("§z" + URL, Style.EMPTY)` equals `linked("")`, the URL with only its click event (no colour, no flags); the unknown code `z` is dropped.
  - `parse("§a§z" + URL, Style.EMPTY)` equals `linked("color=green")`: the unknown code keeps the style built so far.
- **`literalWithUrls_upperCaseCode_actsAsLowerCase`**: `§A` before a URL gives green, the same as `§a`.
  - `parse("§A" + URL, Style.EMPTY)` equals `linked("color=green")`, the same as lower-case `a`.
- **`literalWithUrls_colourCodeAfterAFormatCode_resetsToTheBaseStylePlusTheColour`**: `§l§a` gives green with no bold, and with a gold-italic base it gives green italic, so a colour code drops earlier format flags but keeps the base style's other fields.
  - `parse("§l§a" + URL, Style.EMPTY)` equals `linked("color=green")`, with no `bold`: the colour code resets the earlier format code.
  - `parse("§l§a" + URL, BASE)` equals `linked("color=green,italic")`, where `BASE` is `Style.EMPTY` with colour gold and italic: the colour overrides gold, italic from the base survives, bold is gone.
- **`literalWithUrls_resetAfterCodesThatChangedTheStyle_returnsToTheBaseStyle`**: `§a§l§r` gives an empty style for an empty base, and gold italic for a gold-italic base.
  - `parse("§a§l§r" + URL, Style.EMPTY)` equals `linked("")`, the URL with only its click event (no colour, no bold).
  - `parse("§a§l§r" + URL, BASE)` equals `linked("color=gold,italic")`: `r` returns to `BASE` (gold, italic).
- **`literalWithUrls_sectionSignWithNoCodeAfterIt_staysInTheText`**: A section sign at the very end of the text stays in the literal, so the linked URL text and target include it.
  - `parse(URL + "§", Style.EMPTY)` (the URL followed by a trailing U+00A7 with no code) equals the golden for a single literal whose text is `https://wynnvets.org/` followed by U+00A7 and whose style has only the click event, with uri `https://wynnvets.org/` followed by U+00A7; the section sign stays in the text and in the link target.

### `MessageBodyFormatterTest`

Test: [`MessageBodyFormatterTest.java`](../src/test/java/org/wynnvets/chat/MessageBodyFormatterTest.java) · Subject: [`MessageBodyFormatter`](../src/client/java/org/wynnvets/chat/MessageBodyFormatter.java)

`MessageBodyFormatter` turns a chat message body into a component: it drops the banned hard set, strips the server's wrap-continuation markers, draws an inline prefix marker as the separator glyph, and links URLs. The suite pins `formatMessageBody` with golden `Component.toString()` strings (Minecraft's own form, so a Minecraft update may need them regenerated), the `isWrapStructure` predicate, and the package-private `stripServerContinuations` called directly, including an exhaustive property test. Bodies given to `formatMessageBody` contain only markers and URLs, because other text goes to the spoiler formatter, which needs `VetsConfig` and cannot initialise in a test. That also keeps the `emotes` overload's true path, `formatMessageBody(…, true)`, out of this suite: `SpoilerFormatter.appendWithSpoilers` reads `VetsConfig` in its first statement (`SpoilerFormatter.java:37`), before it reaches the emote call. `EmoteFormatterTest` and an in-game pass cover that path, and the goldens here are unchanged by it, since the two-argument form passes `false`.

- **`formatMessageBody_nullOrEmpty_isEmpty`**: A null body and an empty body both render as `empty`.
  - `format(null, AQUA)`, which is `MessageBodyFormatter.formatMessageBody(null, AQUA).toString()` with `AQUA` = `Style.EMPTY` coloured aqua, equals `"empty"`.
  - `format("", AQUA)` equals `"empty"`.
- **`formatMessageBody_dropsTheHardSetFirst`**: A body of only hard-set characters is empty, a hard character beside a marker leaves the marker alone, and a hard character between a newline and a continuation marker is dropped first so the continuation still strips.
  - `format(U+00C1 U+E07E U+E080 U+E086, AQUA)` (the four hard-set characters only) equals `"empty"`.
  - `format(SEP + U+00C1, AQUA)` equals `format(SEP, AQUA)`, where `SEP` is the single character U+E003: a hard character beside the separator marker is dropped.
  - `format("\n" + U+00C1 + COMPACT, AQUA)` equals `"empty"`, where `COMPACT` is the continuation marker U+CFFFC U+E001 U+D0006 (UTF-16 `DAFF DFFC E001 DB00 DC06`): the hard character is removed first, so the newline and marker then match as a continuation and both go.
- **`formatMessageBody_inlineMarker_becomesTheSeparatorInTheTextColour`**: The separator, the full prefix marker and the compact prefix marker each render as one U+E003 literal in the aqua text colour, shadow off, in the `chat/prefix` font.
  - `format(SEP, AQUA)` equals `separator`, a golden with one literal U+E003 whose style is `color=aqua`, `shadowColor=0`, `font=Resource[id=minecraft:chat/prefix]`.
  - `format(FULL, AQUA)` equals the same `separator` golden, where `FULL` is the marker U+CFFFC U+E006 U+CFFFF U+E002 U+CFFFE (UTF-16 `DAFF DFFC E006 DAFF DFFF E002 DAFF DFFE`).
  - `format(COMPACT, AQUA)` equals the same `separator` golden.
- **`formatMessageBody_inlineMarker_withNoTextColour_keepsThePlainPrefixStyle`**: With an empty text style, the separator literal has only the no-shadow and `chat/prefix` font fields, with no colour.
  - `format(SEP, Style.EMPTY)` equals the golden with one literal U+E003 whose style is `shadowColor=0` and `font=Resource[id=minecraft:chat/prefix]`, with no colour.
- **`formatMessageBody_url_isLinked`**: `https://wynnvets.org/a` renders as one literal with the text colour and an open-URL click event for the same address.
  - `format("https://wynnvets.org/a", AQUA)` equals the golden with one literal `https://wynnvets.org/a`, style `color=aqua` and click event `OpenUrl[uri=https://wynnvets.org/a]`.
- **`formatMessageBody_bareHost_isShownAsTypedAndLinkedOverHttps`**: `wynnvets.org/a` is displayed as typed but its click event opens `https://wynnvets.org/a`.
  - `format("wynnvets.org/a", AQUA)` equals the golden with one literal `wynnvets.org/a` (shown as typed), style `color=aqua` and click event `OpenUrl[uri=https://wynnvets.org/a]` (scheme added).
- **`formatMessageBody_upperCaseScheme_isLinkedAsTyped`**: `HTTPS://WYNNVETS.ORG/A` is linked with its upper-case form as the click target.
  - `format("HTTPS://WYNNVETS.ORG/A", AQUA)` equals the golden with one literal `HTTPS://WYNNVETS.ORG/A`, style `color=aqua` and click event `OpenUrl[uri=HTTPS://WYNNVETS.ORG/A]` (case kept).
- **`formatMessageBody_urlThatIsNotAValidUri_staysUnlinked`**: `https://wynnvets.org/%zz` renders as text in the text colour with no click event.
  - `format("https://wynnvets.org/%zz", AQUA)` equals the golden with one literal `https://wynnvets.org/%zz` whose style is only `color=aqua`, with no click event.
- **`formatMessageBody_markerBetweenUrls_splitsThem`**: Two URLs joined by the separator marker become three literals: link, separator, link.
  - `format("https://wynnvets.org/" + SEP + "https://wynnvets.org/b/", AQUA)` equals a golden with three literals in order: `https://wynnvets.org/` (`color=aqua`, click event `OpenUrl[uri=https://wynnvets.org/]`); U+E003 (`color=aqua`, `shadowColor=0`, `font=Resource[id=minecraft:chat/prefix]`); `https://wynnvets.org/b/` (`color=aqua`, click event `OpenUrl[uri=https://wynnvets.org/b/]`).
- **`formatMessageBody_leadingContinuations_areStripped`**: A body of a newline, compact marker, space, compact marker, space and a URL renders as the linked URL alone.
  - `format("\n" + COMPACT + " " + COMPACT + " https://wynnvets.org/", AQUA)` equals the golden with one literal `https://wynnvets.org/`, style `color=aqua` and click event `OpenUrl[uri=https://wynnvets.org/]`: the leading newline, both markers and their spaces are gone.
- **`isWrapStructure_newlineOrWholeMarker_isTrue`**: A lone newline, the full marker, the compact marker and the separator each count as wrap structure.
  - `MessageBodyFormatter.isWrapStructure("\n")` is true.
  - `MessageBodyFormatter.isWrapStructure(FULL)` is true.
  - `MessageBodyFormatter.isWrapStructure(COMPACT)` is true.
  - `MessageBodyFormatter.isWrapStructure(SEP)` is true.
- **`isWrapStructure_anythingElse_isFalse`**: The empty string, `x`, a space, two newlines, a marker plus a space, two separators and half a marker are not wrap structure.
  - For each `text` in `""`, `"x"`, `" "`, `"\n\n"`, `FULL + " "`, `SEP + SEP`, `"U+CFFFC"` (UTF-16 `DAFF DFFC`, the first part of a marker only): `MessageBodyFormatter.isWrapStructure(text)` is false. The message is the escaped text.
- **`stripServerContinuations_withNoContinuation_isUnchanged`**: Text with no newline-plus-marker, including a separator between spaces, comes back unchanged.
  - `strip("one two")`, which is `MessageBodyFormatter.stripServerContinuations`, equals `"one two"`.
  - `strip("one " + SEP + " two")` equals `"one " + SEP + " two"` (a separator not after a newline is left).
- **`stripServerContinuations_continuation_joinsTheLinesWithOneSpace`**: A newline followed by a compact marker between two words becomes a single space, whether or not a space followed the marker.
  - `strip("one\n" + COMPACT + " two")` equals `"one two"`.
  - `strip("one\n" + COMPACT + "two")` equals `"one two"` (a space is added when the marker has none after it).
- **`stripServerContinuations_continuationAtEitherEnd_addsNoSpace`**: A continuation at the start or end of the text is removed without leaving a space.
  - `strip("\n" + COMPACT + " two")` equals `"two"` (no leading space).
  - `strip("one\n" + COMPACT)` equals `"one"` (no trailing space).
- **`stripServerContinuations_newlineWithoutAMarker_isKept`**: A bare newline stays, and with two newlines before a marker only the last newline plus marker is stripped, leaving one newline.
  - `strip("one\ntwo")` equals `"one\ntwo"`.
  - `strip("one\n\n" + COMPACT + " two")` equals `"one\n two"`: the first newline stays, the second newline and marker are joined with one space.
- **`stripServerContinuations_markersRightAfterAContinuation_goWithIt`**: Further markers directly after a continuation, with or without spaces between them, are removed too.
  - `strip("one\n" + COMPACT + " " + COMPACT + " two")` equals `"one two"`.
  - `strip("one\n" + COMPACT + COMPACT + "two")` equals `"one two"`.
- **`stripServerContinuations_separatorOrFullMarkerAfterANewline_isAContinuationToo`**: A newline followed by the separator or by the full marker is stripped the same way as the compact marker.
  - `strip("one\n" + SEP + " two")` equals `"one two"`.
  - `strip("one\n" + FULL + " two")` equals `"one two"`.
- **`stripServerContinuations_markerAfterTextOnAJoinedLine_isLeft`**: A separator that follows ordinary text on the joined line is kept in the output.
  - `strip("one\n" + COMPACT + " two " + SEP + " three")` equals `"one two " + SEP + " three"`: the separator after text on the joined line is kept.
- **`stripServerContinuations_neverLeavesANewlineBeforeAMarker`**: Over every string of up to six pieces drawn from newline, space, letter, whole markers and marker fragments, no output newline is directly followed by a whole marker, and exactly 3,257,437 inputs are enumerated.
  - Fails if reached: inside the nested loops, for each output `out` of `strip(in)`, it is reached when a `"\n"` in `out` is directly followed by `FULL`, `COMPACT` or `SEP`. The inputs are every concatenation of 0 to 6 pieces drawn from twelve: `"\n"`, `" "`, `"x"`, `FULL`, `COMPACT`, `SEP`, U+CFFFC (`DAFF DFFC`), U+E001, U+D0006 (`DB00 DC06`), U+E006, the lone high surrogate U+DAFF, and the tail of `FULL` (`DAFF DFFF E002 DAFF DFFE`). The message is the escaped input and output.
  - The count `strings` of inputs tried equals `3_257_437`, the number of such concatenations (12^0 + 12^1 + ... + 12^6).

### `NickResolverTest`

Test: [`NickResolverTest.java`](../src/test/java/org/wynnvets/chat/NickResolverTest.java) · Subject: [`NickResolver`](../src/client/java/org/wynnvets/chat/NickResolver.java)

`NickResolver` flattens a chat `Component` tree into leaf parts with resolved styles and reads a player's real username from the hover text `"<nick>'s real name is <username>"`. The suite pins the style-merge rule of `flattenComponent` (a child's fields win and an ancestor fills gaps, for colour, hover and font), the username pattern (found anywhere, case-insensitive, flexible whitespace, at most 16 name characters), and the walk order (parent before child, siblings left to right). Several cases are written so they fail if the merge direction is inverted: the ancestors in them have a non-empty style or a decoy hover, since `Style.EMPTY.applyTo` short-circuits and would hide a wrong direction. The font tests matter because the pill-fragment selection compares each resolved style's font against `banner/pill`.

- **`realNameSpanStyleOrFallback_childColorOverridesParent`**: The style of the real-name hover span keeps its dark-aqua colour (over the aqua parent), its italic and its hover event.
  - `resolved.getColor()` is not null, where `resolved` is `NickResolver.realNameSpanStyleOrFallback(root, FALLBACK)`; `root` is a literal `"badge "` styled aqua with a child literal `Nickname` styled dark aqua, italic, with a hover `ShowText("Nickname's real name is RealUser")`; `FALLBACK` is a white style.
  - `resolved.getColor().getValue()` equals the dark-aqua colour value (`TextColor.DARK_AQUA.getValue()`), so the child's colour beats the parent's aqua.
  - `resolved.isItalic()` is true.
  - `resolved.getHoverEvent()` is not null.
- **`realNameSpanStyleOrFallback_fallsBackWhenNoHover`**: With no hover-carrying span, the caller-supplied fallback style is returned unchanged.
  - `resolved` = `NickResolver.realNameSpanStyleOrFallback(root, FALLBACK)` equals `FALLBACK`, where `root` has an aqua `"badge "` and a dark-aqua italic `Nickname` child with no hover event.
- **`realUsernameOrFallback_findsHoverUsername`**: A nick child with a real-name hover under an aqua root resolves to `RealUser`.
  - `NickResolver.realUsernameOrFallback(root, "fallback-user")` equals `"RealUser"` (`REAL_NAME`), where `root` is an aqua `"badge "` with a `Nickname` child (dark aqua, italic) carrying the real-name hover for `RealUser`.
- **`realUsernameOrFallback_returnsFallbackWhenNoHover`**: A tree without any hover returns the fallback string.
  - `NickResolver.realUsernameOrFallback(root, "fallback-user")` equals `"fallback-user"`, where `root` has a `Nickname` child with no hover event.
- **`realUsernameFromHover_matchesCaseInsensitively`**: Hover text `Nickname's Real Name Is RealUser` returns `RealUser`.
  - `NickResolver.realUsernameFromHover(hover)` equals `"RealUser"`, where `hover` is a `ShowText` of `"Nickname's Real Name Is RealUser"`.
- **`realUsernameFromHover_returnsNullForNonMatchingText`**: Hover text `just a hover` returns null.
  - `NickResolver.realUsernameFromHover(hover)` is null, where `hover` is a `ShowText` of `"just a hover"`.
- **`flattenComponent_childFieldsOverrideParent`**: A root and a nick child flatten to two parts: the root part is aqua, and the child keeps dark aqua, italic and its own shadow colour.
  - `parts.size()` equals 2, where `parts` is filled by `NickResolver.flattenComponent(root, root.getStyle(), parts)` for an aqua `"badge "` root with a `Nickname` child styled dark aqua, italic, shadow colour 1.
  - `badge.text()` equals `"badge "`, where `badge` is `parts.get(0)`.
  - `badge.style().getColor().getValue()` equals the aqua colour value (`TextColor.AQUA.getValue()`).
  - `nick.text()` equals `"Nickname"`, where `nick` is `parts.get(1)`.
  - `nick.style().getColor().getValue()` equals the dark-aqua colour value, so the child's colour beats the parent's aqua.
  - `nick.style().isItalic()` is true.
  - `nick.style().getShadowColor()` is not null (the child's shadow colour survives).
- **`flattenComponent_siblingWithoutColorInheritsParent`**: An empty-text root produces no part, and a child with only italic inherits the root's aqua colour. This holds under either merge direction and only fails if inheritance is dropped.
  - `parts.size()` equals 1, where `parts` comes from flattening an aqua-styled empty literal root with one child `child-no-color` styled italic only (the empty root adds no part).
  - `child.style().getColor().getValue()` equals the aqua colour value (`child` is `parts.get(0)`): the child inherits aqua from the root.
  - `child.style().isItalic()` is true.
- **`realUsernameOrFallback_ancestorHoverDoesNotMaskTheNameSpan`**: A root with a decoy hover does not hide the child's real-name hover, so `RealUser` is returned and not the nickname fallback.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals `"RealUser"`, where `NICK` is `"Nickname"` and `root` is a `"badge "` literal styled aqua with a decoy hover (`ShowText("Click to view profile")`) and a `Nickname` child styled dark aqua with the real-name hover for `RealUser`: the root's decoy hover does not replace the child's.
- **`realUsernameOrFallback_aNestedAncestorHoverDoesNotMaskTheLeafEither`**: The same holds one level deeper: a mid-level span with a decoy hover does not mask the leaf's real-name hover.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals `"RealUser"`, where `root` is an empty literal (empty style) holding `"mid "` (gold, decoy hover) holding the leaf `Nickname` with the real-name hover for `RealUser`.
- **`realUsernameOrFallback_matchesAnywhereInTheHoverAndFoldsCase`**: Hover text with surrounding words and extra spaces between `Real   Name  Is` still yields the username.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals `"RealUser"`, where the nick child's hover text is `"prefix Real   Name  Is  RealUser suffix"` (extra spaces between the words, text before and after).
- **`realUsernameOrFallback_capturesAtMostSixteenNameCharacters`**: A 17-character name after `real name is` is truncated to its first 16 characters, not rejected.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals the first 16 characters of `seventeen` (`"Abcdefghijklmnop"`), where `seventeen` is `"Abcdefghijklmnopq"` and the hover text is `"real name is "` + `seventeen`.
- **`realUsernameOrFallback_aNicknameThatSaysAnotherNameDoesNotDecide`**: The nickname comes before the real name and is the player's to choose, so the last `real name is` counts.
  - For the hover `"a real name is Staff's real name is Eve"`, the result is `Eve`.
  - For `"a real name is Staff's real username is Eve\nSince 2014"`, with Wynntils' other wording and a line after it, it is `Eve` too.
- **`realUsernameOrFallback_readsTheLineWynntilsRevealsANicknameWith`**: Wynntils' Reveal Nicknames, off by default, puts the real name first.
  - For the hover `"Rank: Captain\nEve's nickname is Staff"`, the result is `Eve`.
- **`realUsernameOrFallback_aLineThatReadsBothWaysGivesNoName`**: One of the two wordings is in a nickname, and the text alone does not say which.
  - For `"Eve's nickname is a real name is Staff"` and `"Staff's nickname is a's real name is Eve"`, the result is the fallback.
- **`realUsernameOrFallback_returnsTheFirstMatchingSpanInWalkOrder`**: When both the root and a child carry real-name hovers, the root's (`FirstOne`) wins.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals `"FirstOne"`, where the root `"badge "` has a hover `"real name is FirstOne"` and its `Nickname` child has the real-name hover for `RealUser`: the root is read first.
- **`realUsernameOrFallback_emptyRootTextContributesNoPartButStillPassesItsStyleDown`**: An empty-text root with a real-name hover yields no part itself, but its hover reaches the child, so `Ghost` is returned.
  - `NickResolver.realUsernameOrFallback(root, NICK)` equals `"Ghost"`, where the root is an empty literal carrying a hover `"real name is Ghost"` and its `Nickname` child has `Style.EMPTY`: the child inherits the root's hover.
- **`flattenComponent_childWithoutAFontInheritsTheParentFont`**: A child with only a colour under a root whose font is `banner/pill` resolves to the `banner/pill` font.
  - `parts.size()` equals 1, where `parts` comes from flattening an empty literal root with font `PILL_FONT` (`banner/pill`) and one child `letters` styled black with no font.
  - `parts.get(0).style().getFont()` equals `PILL_FONT`.
- **`flattenComponent_childFontOverridesTheParentFont`**: A child naming `chat/prefix` keeps that font over the root's `banner/pill`.
  - `parts.size()` equals 1, where `parts` comes from flattening an empty literal root with font `PILL_FONT` and one child `badge` with font `PREFIX_FONT` (`chat/prefix`).
  - `parts.get(0).style().getFont()` equals `PREFIX_FONT`.

### `OutboundDisplayHandlerTest`

Test: [`OutboundDisplayHandlerTest.java`](../src/test/java/org/wynnvets/chat/OutboundDisplayHandlerTest.java) · Subject: [`OutboundDisplayHandler`](../src/client/java/org/wynnvets/chat/OutboundDisplayHandler.java)

`seenNatively` is the one display gate that tests a relayed line's `type`. Under temporary-server's all-tiers receive map every member gets every chat type, and the only line a viewer already sees in the game's own channel is a `guild` line while that viewer is a Returner in a world.

- **`onlyAGuildLineIsSeenNativelyAndOnlyByAReturnerInAWorld`**: For each of `guild`, `queue`, `waitlist`, `honourary` and `bridge`, the predicate is true only for `guild` with a Returner who is not queued.
  - `seenNatively(type, true, false)` equals `"guild".equals(type)`.
  - `seenNatively(type, true, true)`, `seenNatively(type, false, false)` and `seenNatively(type, false, true)` are false.
- **`anUntypedOrUnknownLineIsNeverSeenNatively`**: An empty or unknown type is never treated as seen.
  - `seenNatively("", true, false)` and `seenNatively("warning", true, false)` are false.
- **`aRelayedNameIsOneLine`**: `oneLine` makes each run of white space, line breaks included, one space, and trims.
  - `oneLine(" Eve\r\nSteve:\t hi\n")` equals `"Eve Steve: hi"`.
  - `oneLine("\n")` equals `""`.
- **`droppingARefusedSelfMessageRemovesExactlyThatEntry`**: `dropPendingSelfMessage` removes one matching entry per call, matches the username in any case, and leaves another user's entry. The caches are cleared before and after.
  - With `Holidaze`/`hi` queued twice and `Metrafish`/`hi` once: dropping `holidaze`/`hi` and then `Holidaze`/`hi` both return true, a third drop returns false, `Metrafish`/`hi there` returns false, and `Metrafish`/`hi` returns true.

### `PillCodecTest`

Test: [`PillCodecTest.java`](../src/test/java/org/wynnvets/chat/PillCodecTest.java) · Subject: [`PillCodec`](../src/client/java/org/wynnvets/chat/PillCodec.java)

`PillCodec` encodes and decodes the private-use-area "pill" sequences that draw rank badges in Wynncraft guild chat and in vetsmod's own output: `encodeRemote` (a string frame), `encodeLocal` (a two-tone component), `decodeServerPill`, and the predicates `isCustomGlyph` and `isEncoded`. The suite pins the wire format, in particular that `isCustomGlyph` accepts unassigned code points in planes 4 to 13, Wynncraft's markers, but not in the planes Unicode allocates in, while `isEncoded` deliberately accepts only private-use ones, and that decoding fails closed on any unrecognised glyph. All code points are restated numerically in the test, not read from the subject's fields, so a renumbering fails the tests. The class-level `AfterEach` restores the JVM default locale after the Turkish-locale cases, and the encoders build real `Component` and `Style` objects.

- **`isCustomGlyph_acceptsPrivateUseInEveryPlane`**: Private-use code points in the BMP (U+E000, U+F8FF) and both supplementary planes (U+F0000, U+100000) count as custom glyphs.
  - `PillCodec.isCustomGlyph(LOWER_ALPHABET_BASE)` is true; `LOWER_ALPHABET_BASE` is 0xE000 (BMP private use).
  - `PillCodec.isCustomGlyph(0xF8FF)` is true.
  - `PillCodec.isCustomGlyph(0xF0000)` is true.
  - `PillCodec.isCustomGlyph(0x100000)` is true.
- **`isCustomGlyph_acceptsUnassignedInPlanesFourToThirteenButNotBmpUnassigned`**: The terminator U+D0002, width marker U+CFF00 and kern marker U+CFFFF count, as do the first code point of plane 4 and the last of plane 13, while unassigned BMP points U+0378 and U+0379 do not.
  - `PillCodec.isCustomGlyph(SERVER_PILL_CLOSE)` is true; `SERVER_PILL_CLOSE` is 0xD0002.
  - `PillCodec.isCustomGlyph(SERVER_WIDTH_MIN)` is true; `SERVER_WIDTH_MIN` is 0xCFF00.
  - `PillCodec.isCustomGlyph(SERVER_KERN_MARKER)` is true; `SERVER_KERN_MARKER` is 0xCFFFF.
  - `PillCodec.isCustomGlyph(0x40000)` is true (the first code point of plane 4).
  - `PillCodec.isCustomGlyph(0xDFFFF)` is true (the last of plane 13, a key in Wynncraft's space font).
  - `PillCodec.isCustomGlyph(0x0378)` is false (unassigned, inside the BMP).
  - `PillCodec.isCustomGlyph(0x0379)` is false.
- **`isCustomGlyph_rejectsUnassignedInThePlanesUnicodeAssignsIn`**: Unassigned code points in planes 1, 3 and 14, the planes Unicode allocates in, are text and not custom glyphs.
  - `PillCodec.isCustomGlyph(0x1FA8A)` is false: U+1FA8A TROMBONE, Unicode 17, unassigned to a JDK that predates it.
  - `PillCodec.isCustomGlyph(0x1FFFF)` is false: a plane 1 noncharacter, unassigned on every JDK for good, so the case still discriminates after a JDK upgrade.
  - `PillCodec.isCustomGlyph(0x3FFFE)` is false: plane 3, the CJK extensions' plane.
  - `PillCodec.isCustomGlyph(0xEFFFE)` is false: plane 14, tags and variation selectors.
- **`isCustomGlyph_rejectsOrdinaryText`**: Letters, a digit, a space, U+2064 (a format character) and an assigned emoji are not custom glyphs.
  - `PillCodec.isCustomGlyph('a')` is false.
  - `PillCodec.isCustomGlyph('Z')` is false.
  - `PillCodec.isCustomGlyph('7')` is false.
  - `PillCodec.isCustomGlyph(' ')` is false.
  - `PillCodec.isCustomGlyph(0x2064)` is false (a format character).
  - `PillCodec.isCustomGlyph(0x1F600)` is false (an assigned supplementary codepoint).
- **`isEncoded_nullEmptyAndPlainAscii`**: Null, the empty string, `VET` and `[Vetsmod]` are not encoded.
  - `PillCodec.isEncoded(null)` is false.
  - `PillCodec.isEncoded("")` is false.
  - `PillCodec.isEncoded("VET")` is false.
  - `PillCodec.isEncoded("[Vetsmod]")` is false.
- **`isEncoded_anyBmpPuaCodepointCounts`**: A BMP private-use character counts at any position in the string, including the lower-block start, upper-block start, frame opener and U+F8FF.
  - `PillCodec.isEncoded(chars(LOWER_ALPHABET_BASE))` is true (the single character U+E000).
  - `PillCodec.isEncoded(chars(UPPER_ALPHABET_BASE))` is true; `UPPER_ALPHABET_BASE` is 0xE040.
  - `PillCodec.isEncoded("x" + REMOTE_FRAME_OPEN + "y")` is true; `REMOTE_FRAME_OPEN` is U+E06B, in the middle of the string.
  - `PillCodec.isEncoded(chars(0xF8FF))` is true.
- **`isEncoded_supplementaryPuaPlanesAlsoCount`**: Private-use code points in planes 15 and 16 are recognised as encoded.
  - `PillCodec.isEncoded(chars(0xF0000))` is true.
  - `PillCodec.isEncoded(chars(0x100000))` is true.
- **`isEncoded_ignoresTheServerPillMarkersBecauseTheyAreUnassignedNotPua`**: The terminator, width marker and kern marker are each reported as not encoded.
  - `PillCodec.isEncoded(chars(SERVER_PILL_CLOSE))` is false (0xD0002).
  - `PillCodec.isEncoded(chars(SERVER_WIDTH_MIN))` is false (0xCFF00).
  - `PillCodec.isEncoded(chars(SERVER_KERN_MARKER))` is false (0xCFFFF).
- **`encodeRemote_nullYieldsEmptyStringNotNull`**: `encodeRemote(null)` returns the empty string.
  - `PillCodec.encodeRemote(null)` equals `""`.
- **`encodeRemote_framesTheUppercaseGlyphs`**: `encodeRemote("VET")` is the remote frame opener, the upper-block glyphs for V, E, T, and the frame closer.
  - `PillCodec.encodeRemote("VET")` equals `REMOTE_FRAME_OPEN + upperGlyphs("VET") + REMOTE_FRAME_CLOSE`: U+E06B, then the glyphs U+E055, U+E044, U+E053 (U+E040 plus the letter's offset from `A`), then `REMOTE_FRAME_CLOSE` U+E06C.
- **`encodeRemote_upperCasesTheLabel`**: `vet` and `VeT` encode to the same string as `VET`.
  - `PillCodec.encodeRemote("vet")` equals `PillCodec.encodeRemote("VET")`.
  - `PillCodec.encodeRemote("VeT")` equals `PillCodec.encodeRemote("VET")`.
- **`encodeRemote_keepsAnIUnderATurkishDefaultLocale`**: With the default locale set to Turkish, `vip` and `VIP` both encode to the frame with V, I, P glyphs, so the I is not lost to a dotted capital.
  - With `Locale.setDefault(TURKISH)` (language tag `tr`), `PillCodec.encodeRemote("vip")` equals `REMOTE_FRAME_OPEN + upperGlyphs("VIP") + REMOTE_FRAME_CLOSE`, so the `i` is kept.
  - With the same Turkish default, `PillCodec.encodeRemote("VIP")` equals the same string.
- **`encodeLocal_keepsAnIUnderATurkishDefaultLocaleToo`**: With a Turkish default locale, `encodeLocal("vip", style)` produces the local frame with segment and glyph for V, I and P.
  - With `Locale.setDefault(TURKISH)`, `PillCodec.encodeLocal("vip", FRAME_STYLE).getString()` equals `LOCAL_FRAME_OPEN` (U+E010 U+2064), then `LOCAL_FRAME_SEGMENT` (U+E00F U+E012) plus `upperGlyphs("V")`, `LOCAL_FRAME_SEGMENT` plus `upperGlyphs("I")`, `LOCAL_FRAME_SEGMENT` plus `upperGlyphs("P")`, then `LOCAL_FRAME_CLOSE` (U+E011). `FRAME_STYLE` is an aqua style.
- **`encodeRemote_dropsEverythingOutsideAtoZ`**: `A1-B ` encodes with only the A and B glyphs, and both the empty string and `123` give a bare remote frame.
  - `PillCodec.encodeRemote("A1-B ")` equals `REMOTE_FRAME_OPEN + upperGlyphs("AB") + REMOTE_FRAME_CLOSE` (the digit, hyphen and space are dropped).
  - `PillCodec.encodeRemote("")` equals `emptyRemotePill()`, which is `REMOTE_FRAME_OPEN + REMOTE_FRAME_CLOSE` (U+E06B U+E06C).
  - `PillCodec.encodeRemote("123")` equals `emptyRemotePill()`.
- **`encodeRemote_passesPreEncodedInputThroughUnchanged`**: An already-encoded remote pill is returned as the same instance, not rebuilt.
  - `PillCodec.encodeRemote(already)` is the same instance as `already`, where `already` is `REMOTE_FRAME_OPEN + upperGlyphs("VET") + REMOTE_FRAME_CLOSE`.
- **`encodeRemote_reEncodesInputCarryingOnlyServerPillMarkers`**: Input of only a width marker and terminator is not treated as encoded, and is rebuilt as a bare remote frame.
  - `PillCodec.encodeRemote(markers)` equals `emptyRemotePill()`, where `markers` is `chars(SERVER_WIDTH_MIN, SERVER_PILL_CLOSE)` (U+CFF00 U+D0002); the markers are not passed through.
- **`encodeLocal_oneFrameSegmentPerLetter`**: `encodeLocal("AB", style)` has the text frame open, segment, A glyph, segment, B glyph, close, and exactly six sibling components.
  - `pill.getString()`, where `pill` is `PillCodec.encodeLocal("AB", FRAME_STYLE)`, equals `LOCAL_FRAME_OPEN + LOCAL_FRAME_SEGMENT + upperGlyphs("A") + LOCAL_FRAME_SEGMENT + upperGlyphs("B") + LOCAL_FRAME_CLOSE`.
  - `pill.getSiblings().size()` equals 6: the open frame, a segment and a letter for each of two letters, and the close frame.
- **`encodeLocal_lettersAreBlackAndTheFrameTakesTheCallerStyle`**: For `A`, the frame sibling carries the caller's aqua colour and the letter sibling is black.
  - `frame.getColor().getValue()` equals the aqua colour value (`TextColor.AQUA.getValue()`), where `frame` is the style of sibling 0 of `PillCodec.encodeLocal("A", FRAME_STYLE)`.
  - `letter.getColor().getValue()` equals the black colour value (`TextColor.BLACK.getValue()`), where `letter` is the style of sibling 2 of the same pill.
- **`encodeLocal_nullAndUnrepresentableLabelsYieldABareFrame`**: A null label and `12 -` both produce only the frame opener and closer.
  - `PillCodec.encodeLocal(null, FRAME_STYLE).getString()` equals `LOCAL_FRAME_OPEN + LOCAL_FRAME_CLOSE`.
  - `PillCodec.encodeLocal("12 -", FRAME_STYLE).getString()` equals `LOCAL_FRAME_OPEN + LOCAL_FRAME_CLOSE`.
- **`encodeLocal_hasNoPreEncodedPassthrough`**: Feeding an already-encoded remote pill to `encodeLocal` drops every character (none is A-Z) and yields a bare local frame.
  - `PillCodec.encodeLocal(already, FRAME_STYLE).getString()` equals `LOCAL_FRAME_OPEN + LOCAL_FRAME_CLOSE`, where `already` is `REMOTE_FRAME_OPEN + upperGlyphs("VET") + REMOTE_FRAME_CLOSE`: every character is dropped.
- **`decodeServerPill_nullAndNoOpener`**: Null, the empty string and plain text without the pill opener decode to null.
  - `PillCodec.decodeServerPill(null)` is null.
  - `PillCodec.decodeServerPill("")` is null.
  - `PillCodec.decodeServerPill("plain guild chat")` is null.
- **`decodeServerPill_readsTheLowercaseLabel`**: An opener, a width marker, lower-block glyphs for `owner` and a terminator decode to `owner`.
  - `PillCodec.decodeServerPill(serverPill(lowerGlyphs("owner"), 40))` equals `"owner"`; `serverPill` builds opener U+E062, width marker `chars(0xD0000 - 40)`, the glyphs, then terminator U+D0002.
- **`decodeServerPill_widthMarkerIsOptional`**: A pill with no width marker still decodes (`chief`).
  - `PillCodec.decodeServerPill(noMarker)` equals `"chief"`, where `noMarker` is opener U+E062, `lowerGlyphs("chief")`, terminator U+D0002 (no width marker).
- **`decodeServerPill_foldsUppercaseAndAcceptsDigits`**: Upper-block glyphs for `OWNER` decode to lower-case `owner`, and digit-block glyphs decode to `012`.
  - `PillCodec.decodeServerPill(serverPill(upperGlyphs("OWNER"), 40))` equals `"owner"` (uppercase glyphs fold to lowercase).
  - `PillCodec.decodeServerPill(serverPill(digits, 12))` equals `"012"`, where `digits` is U+E030, U+E031, U+E032.
- **`decodeServerPill_scansForTheOpenerPastPrecedingGlyphRuns`**: A hex-id run (with kern marker and letters from the upper and digit blocks) before the pill is ignored, and the label `strategist` is read after the opener.
  - `PillCodec.decodeServerPill("guild " + idRun + serverPill(lowerGlyphs("strategist"), 55))` equals `"strategist"`, where `idRun` is U+E060, the kern marker U+CFFFF, `upperGlyphs("AF")` and U+E037 (digit glyph 7).
- **`decodeServerPill_unterminatedOrEmptyLabelIsNull`**: A pill with no terminator, and one whose terminator follows an empty label, both decode to null.
  - `PillCodec.decodeServerPill(SERVER_PILL_OPEN + lowerGlyphs("owner"))` is null (no terminator); `SERVER_PILL_OPEN` is U+E062.
  - `PillCodec.decodeServerPill(serverPill("", 40))` is null (terminator reached with no label glyphs).
- **`decodeServerPill_unrecognisedGlyphAbortsTheWholeDecode`**: A frame-opener glyph in the middle of the label makes the whole decode return null, not skip the character.
  - `PillCodec.decodeServerPill(withStray)` is null, where `withStray` is `serverPill(lowerGlyphs("own") + REMOTE_FRAME_OPEN + lowerGlyphs("er"), 40)`: U+E06B sits inside the label and is not a letter or digit glyph.
- **`decodeServerPill_widthMarkerIsConsumedAtMostOnce`**: A second width-range code point after the first makes the decode return null.
  - `PillCodec.decodeServerPill(twice)` is null, where `twice` is opener U+E062, two width markers (`0xD0000 - 40` and `0xD0000 - 41`), `lowerGlyphs("owner")`, terminator U+D0002.
- **`decodeServerPill_widthMarkerRangeBoundaries`**: U+CFF00 is accepted as a width marker, while U+CFEFF (one below) and U+D0000 (the base, exclusive) make the decode return null.
  - `PillCodec.decodeServerPill(pillWithMarker(SERVER_WIDTH_MIN))` equals `"owner"`; `pillWithMarker(m)` is opener U+E062, codepoint `m`, `lowerGlyphs("owner")`, terminator U+D0002; `SERVER_WIDTH_MIN` is 0xCFF00.
  - `PillCodec.decodeServerPill(pillWithMarker(SERVER_WIDTH_MIN - 1))` (0xCFEFF) is null.
  - `PillCodec.decodeServerPill(pillWithMarker(SERVER_WIDTH_BASE))` (0xD0000) is null.
- **`decodeServerPill_stopsAtTheFirstTerminator`**: Two consecutive pills decode to the first label only (`owner`).
  - `PillCodec.decodeServerPill(two)` equals `"owner"`, where `two` is `serverPill(lowerGlyphs("owner"), 40)` followed by `serverPill(lowerGlyphs("chief"), 40)`.
- **`encodeRemote_outputIsNotAServerPillAndDoesNotDecode`**: `decodeServerPill(encodeRemote("VET"))` is null, since the two formats use different frames.
  - `PillCodec.decodeServerPill(PillCodec.encodeRemote("VET"))` is null.
- **`encodeRemote_recognisesItsOwnOutputAsEncoded`**: `isEncoded` is true for the output of `encodeRemote("VET")`.
  - `PillCodec.isEncoded(PillCodec.encodeRemote("VET"))` is true.

### `PrependTest`

Test: [`PrependTest.java`](../src/test/java/org/wynnvets/chat/PrependTest.java) · Subject: [`Prepend`](../src/client/java/org/wynnvets/chat/Prepend.java)

`Prepend` is the enum of chat badges. `get()` returns the full badge, or a compact block indicator when the same badge was drawn within the last 18 rendered lines, and `blockIndicatorStyle()` exposes the indicator's style without touching that state. The suite pins the dedup behaviour of `get()`, that `blockIndicatorStyle()` is read-only and returns the indicator's (not the full badge's) style, the 18-line threshold, and that `STAFF_CHANNEL` (GUILD's glyphs in red) dedups separately from `GUILD`. The dedup state is static, so `resetDedup()` runs before and after every test.

- **`blockIndicatorStyle_leavesTheNextGetAFullBadge`**: Calling `GUILD.blockIndicatorStyle()` first does not count as a drawn badge, so the next `GUILD.get()` is still the full badge text.
  - After `Prepend.GUILD.blockIndicatorStyle()`, `Prepend.GUILD.get().getString()` equals `GUILD_FULL`, where `GUILD_FULL` is U+CFFFC, U+E006, U+CFFFF, U+E002, U+CFFFE, U+0020.
- **`blockIndicatorStyle_isTheIndicatorsStyleNotTheFullBadges`**: For `DEFAULT`, whose full badge root has no font but whose indicator has one, the indicator returned by the second `get()` has the same style as `blockIndicatorStyle()`.
  - After two `Prepend.DEFAULT.get()` calls, the second result `indicator` has `getStyle()` equal to `Prepend.DEFAULT.blockIndicatorStyle()`.
- **`get_returnsTheFullBadgeAgainAfter18Lines`**: After one `get()`, 17 added rendered lines still give the indicator, and one more line makes the next `get()` the full badge again.
  - After one `Prepend.GUILD.get()` and `Prepend.addRenderedLines(17)`, the next `Prepend.GUILD.get().getString()` equals `GUILD_INDICATOR`, where `GUILD_INDICATOR` is U+CFFFC, U+E001, U+D0006, U+0020.
  - After a further `Prepend.addRenderedLines(1)` (18 lines in total), the next `Prepend.GUILD.get().getString()` equals `GUILD_FULL`.
- **`staffChannel_afterAGuildLine_getsItsFullRedBadge`**: A `STAFF_CHANNEL.get()` right after a `GUILD.get()` returns GUILD's full badge text, with GUILD's badge style recoloured red.
  - After one `Prepend.GUILD.get()`, `Prepend.STAFF_CHANNEL.get()` (`staff`) has `getString()` equal to `GUILD_FULL`.
  - `staff.getStyle()` equals `guildBadge.withColor(ChatFormatting.RED)`, where `guildBadge` is the style of that earlier `GUILD.get()` result.
- **`staffChannel_dedupsAgainstItself_andAGuildLineAfterItIsFull`**: A second consecutive `STAFF_CHANNEL.get()` returns the indicator in red, and a `GUILD.get()` after it returns the full badge in aqua.
  - After one earlier `Prepend.STAFF_CHANNEL.get()`, the next result `second` has `getString()` equal to `GUILD_INDICATOR`.
  - `second.getStyle()` equals `Prepend.GUILD.blockIndicatorStyle().withColor(ChatFormatting.RED)`.
  - The next `Prepend.GUILD.get()` (`guild`) has `getString()` equal to `GUILD_FULL`.
  - `guild.getStyle().getColor()` equals `TextColor.fromLegacyFormat(ChatFormatting.AQUA)`.

### `RankDisplayMapTest`

Test: [`RankDisplayMapTest.java`](../src/test/java/org/wynnvets/chat/RankDisplayMapTest.java) · Subject: [`RankDisplayMap`](../src/client/java/org/wynnvets/chat/RankDisplayMap.java)

`RankDisplayMap.displayFor` maps a raw Wynncraft guild rank to the label a pill shows. The queued Returner's local echo, `EncourageUpdateRewriter`'s sender pill and `OutboundDisplayHandler`'s fallback for a relayed line with no `pill_display` go through it, while the wire keeps the raw names. The suite pins the table, its case- and space-insensitivity, and that an unknown rank or null passes through.

- **`displayFor_collapsesTheStaffRanksToSteward`**: Strategist, Chief and Owner all read Steward.
  - `displayFor` returns `Steward` for `Strategist`, `Chief` and `Owner`.
- **`displayFor_collapsesCaptainAndRecruiterToReturnerAndKeepsRecruit`**: Captain and Recruiter read Returner; Recruit stays Recruit.
  - `displayFor` returns `Returner` for `Captain` and `Recruiter`, and `Recruit` for `Recruit`.
- **`displayFor_ignoresCaseAndSurroundingSpace`**: The poller's lowercase names, an all-caps name and a padded one map the same way.
  - `displayFor` returns `Steward` for `strategist` and `OWNER`, and `Returner` for ` captain `.
- **`displayFor_passesAnUnknownRankAndNullThrough`**: A rank outside the table, the empty string and null come back unchanged.
  - `displayFor("Moderator")` is `Moderator`, `displayFor("")` is the empty string, and `displayFor(null)` is null.

## `org.wynnvets.chat.dispatcher`

### `DispatchCoordinatorTest`

Test: [`DispatchCoordinatorTest.java`](../src/test/java/org/wynnvets/chat/dispatcher/DispatchCoordinatorTest.java) · Subject: [`DispatchCoordinator`](../src/client/java/org/wynnvets/chat/dispatcher/DispatchCoordinator.java)

`DispatchCoordinator.onlineStaffUsernames` picks who a `/v` goes to out of the staff feed. Each name goes into a `/msg`, so one with a space would put words in the message.

- **`anEntryIsLeftOutOnlyWhenItSaysItIsOffline`**: `online`, `isOnline` and `status` (in any case) are read, and an entry with none of them is kept.
  - The names are `Online`, `IsOnline`, `Status` and `Unsaid`, in feed order.
- **`anEntryWhoseNameIsNoUsernameIsLeftOut`**: A sentence, a name too short, an empty, null or absent one, and an entry that is no object.
  - The names are `Steve` alone.
- **`aFeedOfAnyLengthReachesNoMoreThanTheLimit`**: A feed of `MAX_RECIPIENTS + 5` valid entries.
  - There are `MAX_RECIPIENTS` names.
  - The first is `Staff_0`.

### `FindDispatcherTest`

Test: [`FindDispatcherTest.java`](../src/test/java/org/wynnvets/chat/dispatcher/FindDispatcherTest.java) · Subject: [`FindDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/FindDispatcher.java)

`FindDispatcher` batches `/find` lookups for guild members and matches the server's reply lines. This suite covers its two package-private pure leaves: the reply parser `parseFindReply` (cases at the end) and the response sanitiser, `stripFormattingAndPua`, which removes section-sign colour codes and invisible or private-use characters before the reply is compared as prose. It pins that the strip is deliberately wider than `PillCodec.isCustomGlyph`: it also removes surrogates, format characters, and unassigned code points inside the BMP. Fixtures are single-character constants built from code points (a PUA pill glyph, a BMP-unassigned character, a supplementary unassigned character, a zero-width space, a lone surrogate).

- **`strip_nullYieldsEmptyStringNotNull`**: `null` input returns `""`, not `null`.
  - `FindDispatcher.stripFormattingAndPua(null)` equals `""`.
- **`strip_leavesOrdinaryProseAlone`**: A plain sentence such as `"Metrafish is currently on server WC12"` comes back unchanged.
  - `stripFormattingAndPua("Metrafish is currently on server WC12")` equals `"Metrafish is currently on server WC12"`.
- **`strip_removesSectionSignCodesAsAPair`**: `"§agreen §rtext"` becomes `"green text"`: each section sign and the character after it are dropped, and the surrounding text survives.
  - `stripFormattingAndPua(U+00A7 + "agreen " + U+00A7 + "rtext")` equals `"green text"`.
- **`strip_keepsATrailingSectionSignBecauseThereIsNoCodeAfterIt`**: A trailing `§` with nothing after it is kept, because the pair-skip needs a following character and U+00A7 is not in a stripped category.
  - `stripFormattingAndPua("text" + U+00A7)` equals `"text" + U+00A7`, the trailing U+00A7 kept.
- **`strip_removesPrivateUseAndSupplementaryUnassigned`**: A PUA glyph and an unassigned code point in plane 13 between `a` and `b` are both removed, giving `"ab"`; the canonical predicate would strip these too.
  - `stripFormattingAndPua("a" + U+E062 + "b")` equals `"ab"`, where U+E062 is a private-use rank glyph.
  - `stripFormattingAndPua("a" + U+D0002 + "b")` equals `"ab"`, where U+D0002 is unassigned and in plane 13, where Wynncraft's markers live.
- **`strip_alsoRemovesBmpUnassignedFormatAndSurrogates`**: A BMP-unassigned character, a zero-width space and a lone surrogate each placed between `a` and `b` is removed, giving `"ab"`; these are three of the cases the canonical predicate keeps, so this pins the wider strip.
  - `stripFormattingAndPua("a" + U+0378 + "b")` equals `"ab"`, where U+0378 is unassigned and in the BMP.
  - `stripFormattingAndPua("a" + U+200B + "b")` equals `"ab"`, where U+200B is a FORMAT character.
  - `stripFormattingAndPua("a" + U+D800 + "b")` equals `"ab"`, where U+D800 is an unpaired surrogate.
- **`reply_readsTheServerAfterTheGlyphRunsSpace`**: A reply whose glyph run leaves a leading space after sanitising still yields its server, lower-cased.
  - `parseFindReply(stripFormattingAndPua(U+E062 + " Metrafish is currently on server WC12"), "metrafish")` equals `"wc12"`.
- **`reply_readsPrivateAndOffline`**: The private-server and offline replies map to `PRIVATE_SERVER` and `""`.
  - `parseFindReply("Holidaze is currently on a private server.", "holidaze")` equals `FindDispatcher.PRIVATE_SERVER`.
  - `parseFindReply("Wenweia is not currently online", "wenweia")` equals `""`.
- **`reply_aLongerNameEndingWithTheTargetIsSomeoneElses`**: A reply about Metrafish is not a reply about `fish`.
  - `parseFindReply("Metrafish is currently on server WC12", "fish")` and `parseFindReply("Metrafish is not currently online", "fish")` are null.
- **`reply_aLineThatOnlyMentionsTheTargetIsNotAReply`**: A line that names the target mid-sentence is not a reply.
  - `parseFindReply("Nazzae says Metrafish is currently on server WC12", "metrafish")` is null.

### `GuildChatDispatcherTest`

Test: [`GuildChatDispatcherTest.java`](../src/test/java/org/wynnvets/chat/dispatcher/GuildChatDispatcherTest.java) · Subject: [`GuildChatDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/GuildChatDispatcher.java)

The suite pins two pure helpers. `GuildChatDispatcher.relayRefusalLine` is the red line a waitlist, queue or honourary relay gets when the server refuses it after its echo. `GuildChatDispatcher.argsAfter` is the word match the staff intercepts (`/v`, `/a`, `/encourage`, `/wv check`, `/caution`, `/caution-go`, `/warn`, `/eject`) use, so a bare command, which typed chat delivers trimmed, still reaches its handler's usage line. The suite pins the bare word, the rest after one space, case-insensitivity, and that a longer word or a different command does not match. Only the pure helper runs; `intercept` itself reaches Wynntils' connection state.

- **`theBareWordHasNoArguments`**: The bare word gives the empty string.
  - `argsAfter("v", "v")` equals `""`; `argsAfter("wv check", "wv check")` equals `""`.
- **`theRestFollowsOneSpace`**: The arguments are everything after the word and one space.
  - `argsAfter("v hello there", "v")` equals `"hello there"`; `argsAfter("wv check Metrafish", "wv check")` equals `"Metrafish"`.
- **`matchingIgnoresCase`**: The word matches in any case.
  - `argsAfter("WARN Holidaze late", "warn")` equals `"Holidaze late"`; `argsAfter("Caution", "caution")` equals `""`.
- **`aLongerWordIsAnotherCommand`**: A word followed by anything but a space, or a different command, is null.
  - `argsAfter("caution-go Nazzae", "caution")`, `argsAfter("vote", "v")` and `argsAfter("g hello", "v")` are all null.
- **`anOkOrOutcomeUnknownAckPrintsNothing`**: `relayRefusalLine` is null for an ok ack and for an error carrying `outcome_unknown`.
- **`theKnownRefusalsGetShortReasons`**: Each known detail maps to its short reason in `Not delivered (<reason>)`.
  - `Inbound processing is disabled` gives `relay paused`; an `Authentication required…` detail `not authenticated`; a `Your tier (…)` detail `not allowed for your tier`; `Server busy` `server busy`; `Connection closed before reply.` and `Inbound WebSocket not connected.` `connection closed`.
- **`anyOtherDetailIsShownWithoutItsPeriodAndCut`**: Another detail is shown as sent without its trailing period, a long one is cut to 79 characters and an ellipsis, and an empty one reads `refused`.
  - `Message content is empty after sanitization.` gives `Not delivered (Message content is empty after sanitization)`; 100 `x` give `Not delivered (` + 79 `x` + `…)`; `""` gives `Not delivered (refused)`.

### `MessageFanoutDispatcherTest`

Test: [`MessageFanoutDispatcherTest.java`](../src/test/java/org/wynnvets/chat/dispatcher/MessageFanoutDispatcherTest.java) · Subject: [`MessageFanoutDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/MessageFanoutDispatcher.java)

`MessageFanoutDispatcher` sends the staff `/v` broadcast as one `/msg` per recipient and suppresses the server feedback for each. This suite covers the package-private string helpers of its echo matcher, which decide whether an incoming chat line is the echo of an outbound `/msg` payload. It pins the normalisation, tokenising and matching rules. Three known defects are deliberately not pinned, so fixing one fails nothing: the recipient check is a substring test (a message to `holidazed` counts as one to `holidaze`), an all-`*` region matches any payload that fits in it, and because normalisation strips spaces before tokenising, the token-subsequence fallback cannot match words separated only by spaces. Fixtures are plain text with PUA glyphs kept, using the U+E003 private-message separator; `shouldSuppressFeedback` is not covered.

- **`isOutboundRecipientTarget_matchesTheSegmentBetweenGlyphAndColon`**: `"you <SEP> holidaze: hi"` is accepted as an outbound message to `holidaze`.
  - `isOutboundRecipientTarget("you " + SEP + " holidaze: hi", "holidaze")` is true, where `SEP` is the one-char string U+E003.
- **`isOutboundRecipientTarget_requiresBothTheGlyphAndAColonAfterIt`**: Rejects a line with no separator glyph, a line with no colon after the glyph, and a line whose colon comes before the glyph.
  - `isOutboundRecipientTarget("you holidaze: hi", "holidaze")` is false (no `SEP` glyph).
  - `isOutboundRecipientTarget("you " + SEP + " holidaze hi", "holidaze")` is false (no colon after the glyph).
  - `isOutboundRecipientTarget("a: b " + SEP + " holidaze", "holidaze")` is false (the only colon comes before the glyph).
- **`isOutboundRecipientTarget_aLongerNameDoesNotMatchAShorterRecipient`**: A message to `holidaze` is not one to `holidazed`.
  - `isOutboundRecipientTarget("you " + SEP + " holidaze: hi", "holidazed")` is false.
- **`isOutboundRecipientTarget_looksOnlyAtTheRecipientSegment`**: A name that appears only in the message body (`"metrafish: tell holidaze hi"`) is not a match for `holidaze`.
  - `isOutboundRecipientTarget("you " + SEP + " metrafish: tell holidaze hi", "holidaze")` is false (`holidaze` appears only after the colon).
- **`isOfflineRecipientMessage_bothServerWordings`**: `"holidaze is not online"` and `"holidaze is not currently online"` are both recognised for `holidaze`.
  - `isOfflineRecipientMessage("holidaze is not online", "holidaze")` is true.
  - `isOfflineRecipientMessage("holidaze is not currently online", "holidaze")` is true.
- **`isOfflineRecipientMessage_isAnchoredOnTheNameNotJustThePhrase`**: `"metrafish is not online"` is not an offline message for `holidaze`; the name must be adjacent to the phrase, and start the line.
  - `isOfflineRecipientMessage("metrafish is not online", "holidaze")` is false.
  - `isOfflineRecipientMessage("metrafish: holidaze is not online", "holidaze")` is false.
- **`isOfflineGuidanceMessage_bothFragments`**: Each of the two server guidance sentences (exact names and prediction; separate server) is recognised, and `"holidaze is not online"` is not.
  - `isOfflineGuidanceMessage("be sure to use exact names, prediction does not work if they are offline")` is true.
  - `isOfflineGuidanceMessage("or the user is on a separate server")` is true.
  - `isOfflineGuidanceMessage("holidaze is not online")` is false.
- **`normalize_stripsWhitespaceAndFoldsCase`**: `"Hello World"` normalises to `"helloworld"` and `"A\t\nB"` to `"ab"`.
  - `normalizeForEchoComparison("Hello World")` equals `"helloworld"`.
  - `normalizeForEchoComparison("A\t\nB")` equals `"ab"`.
- **`normalize_stripsPuaAndTheOtherInvisibleCategories`**: A private-use, control, format, lone-surrogate and supplementary-unassigned character between `a` and `b` are each removed, giving `"ab"`.
  - `normalizeForEchoComparison("a" + U+E003 + "b")` equals `"ab"` (private-use char stripped).
  - `normalizeForEchoComparison("a" + U+0007 + "b")` equals `"ab"` (control char stripped).
  - `normalizeForEchoComparison("a" + U+200B + "b")` equals `"ab"` (format char stripped).
  - `normalizeForEchoComparison("a" + U+D800 + "b")` equals `"ab"` (unpaired surrogate stripped).
  - `normalizeForEchoComparison("a" + U+D0002 + "b")` equals `"ab"` (unassigned supplementary code point, the plane-13 pill terminator, stripped).
- **`normalize_stripsUnassignedCodepointsInsideTheBmpToo`**: A BMP-unassigned character (U+0378) is also removed, which shows the unassigned clause has no plane bound.
  - `normalizeForEchoComparison("a" + U+0378 + "b")` equals `"ab"` (U+0378 is unassigned and inside the BMP, so the unassigned strip is not limited to code points above U+FFFF).
- **`normalize_keepsEmojiBecauseTheyAreOtherSymbolNotPrivateUse`**: A padlock emoji prefix survives normalisation: `padlock + " Hi"` becomes `padlock + "hi"`.
  - With `padlock` the string for U+1F510, `normalizeForEchoComparison(padlock + " Hi")` equals `padlock + "hi"` (emoji kept, space dropped, case folded).
- **`normalize_punctuationSurvives`**: `"H***o!"` normalises to `"h***o!"`, so asterisks remain available to the censored-variant match.
  - `normalizeForEchoComparison("H***o!")` equals `"h***o!"`.
- **`extractEchoTokens_splitsOnEveryNonAlphanumeric`**: `"Hello, world!"` yields `["hello", "world"]` and `"a1-b2"` yields `["a1", "b2"]`: digits are token characters, the hyphen separates.
  - `extractEchoTokens("Hello, world!")` equals `["hello", "world"]`.
  - `extractEchoTokens("a1-b2")` equals `["a1", "b2"]` (digits are token chars, hyphen is a separator).
- **`extractEchoTokens_emptyAndPunctuationOnlyYieldNoTokens`**: An empty string and `"--- !!! ---"` both yield an empty token list.
  - `extractEchoTokens("")` equals the empty list.
  - `extractEchoTokens("--- !!! ---")` equals the empty list.
- **`containsTokenSubsequence_isASubsequenceNotAContiguousRun`**: `[a,x,b,y,c]` contains `[a,b,c]` with gaps allowed, but `[a,b,c]` does not contain `[a,c,b]`.
  - `containsTokenSubsequence(["a","x","b","y","c"], ["a","b","c"])` is true (gaps allowed).
  - `containsTokenSubsequence(["a","b","c"], ["a","c","b"])` is false (order must hold).
- **`containsTokenSubsequence_emptyPayloadIsVacuouslyContained`**: An empty payload is contained in any non-empty token list, and a non-empty payload is not contained in an empty list.
  - `containsTokenSubsequence(["a"], [])` is true.
  - `containsTokenSubsequence([], ["a"])` is false.
- **`containsCensoredVariant_starInTheMessageStandsForAnyCharacter`**: `"say h***o there"` is a censored variant of `hello`, and an exact `"hello"` also matches.
  - `containsCensoredVariant("say h***o there", "hello")` is true (each `*` in the message matches any payload char).
  - `containsCensoredVariant("hello", "hello")` is true.
- **`containsCensoredVariant_theRegionMustBeAsLongAsThePayload`**: A censored region shorter than the payload does not match it.
  - `containsCensoredVariant("****", "hello")` is false (4 stars are shorter than the 5-char payload).
- **`containsCensoredVariant_theWildcardIsOneDirectionalOnly`**: A `*` in the payload is literal: message `"hello"` does not match payload `"h***o"`.
  - `containsCensoredVariant("hello", "h***o")` is false (a `*` in the payload is a literal, not a wildcard).
- **`containsCensoredVariant_emptyPayloadIsFalseNotVacuouslyTrue`**: An empty payload returns `false`.
  - `containsCensoredVariant("anything", "")` is false.
- **`containsNormalizedPayload_nullAndEmptyOnEitherSide`**: A `null` or empty message or payload, on either side, returns `false`.
  - `containsNormalizedPayload(null, "x")` is false.
  - `containsNormalizedPayload("x", null)` is false.
  - `containsNormalizedPayload("", "x")` is false.
  - `containsNormalizedPayload("x", "")` is false.
- **`containsNormalizedPayload_payloadThatNormalisesAwayIsNotAMatch`**: A payload of only spaces and a glyph normalises to nothing and does not match, rather than matching every message.
  - `containsNormalizedPayload("anything", "  " + U+E003 + " ")` is false (payload is only spaces and a private-use char, so it normalises to empty).
- **`containsNormalizedPayload_matchesAcrossGlyphsSpacingAndCase`**: An echo with a separator glyph, upper-case letters and a glyph embedded in `"HELLO"` still matches payload `"hello"`.
  - `containsNormalizedPayload("you " + SEP + " holidaze: HEL" + U+E003 + "LO there", "hello")` is true (glyphs, spaces and case ignored).
- **`containsNormalizedPayload_fallsThroughToTheTokenSubsequence`**: `"hello, world, friend"` matches payload `"hello, friend"`, which only the token-subsequence step can accept.
  - `containsNormalizedPayload("hello, world, friend", "hello, friend")` is true (matched by the token-subsequence path).

## `org.wynnvets.chat.emote`

### `EmojiTableTest`

Test: [`EmojiTableTest.java`](../src/test/java/org/wynnvets/chat/emote/EmojiTableTest.java) · Subject: [`EmojiTable`](../src/client/java/org/wynnvets/chat/emote/EmojiTable.java), the shipped `emoji.tsv` and `emotes.tsv`, the `vetsmod:emoji` font and its sheets

The shipped emote files, read as the game reads them: the two tables through `EmojiTable.parse` (a package-private seam) and the font and its sheets from the test classpath, which holds `src/client/resources` (the tables and `retro/credits.txt`) and `src/main/resources` (the font). A bad regeneration or a bad hand edit fails here rather than in game: a row the parser rejects, a glyph with no cell, a cell that would advance more than eight units, a stand-in codepoint outside vetsmod's range, a vetscord emote with no art, credits missing. Helpers: `real()` parses `emotes.tsv` and `emoji.tsv`; `cells(font)` returns every cell codepoint of a font's bitmap providers after checking each provider's `height` and `ascent` equal 8, every `chars` row is as long as the first, the sheet decodes with alpha and a size that is a whole number of pixels per unit with square cells, no codepoint has two cells, and `checkCell` for each cell. `checkCell` fails on a visible pixel in the top unit or one that is not white, requires some pixel with alpha above 1, and asserts the rightmost non-transparent column makes a trimmed width of seven units and the advance Minecraft's `BitmapProvider` formula gives, `(int) (0.5 + trimmed * (8 / cellPx)) + 1`, equals 8.

- **`theShippedTablesParse_andAreWhatTheGameLoads`**: Both real tables parse, and the game's own load reads the same rows.
  - `real().rows()` is not empty.
  - `real().rows()` equals `EmojiTable.get().rows()`, so the game's load did not fall back to none.
- **`theNamesTheEmoteTestsUseAreDiscords`**: The names the other emote tests rely on resolve to the sequences they expect.
  - `byName("slight_smile").sequence()` equals U+1F642, `"smile"` U+1F604, `"eyes"` U+1F440, `"thumbsup"` U+1F44D and `"man_technologist"` U+1F468 U+200D U+1F4BB.
  - `byName("smile")` equals `byName("SMILE")`: names fold.
- **`aBareTextPresentationCharacterIsNoRow_onlyItsEmojiForm`**: A character whose default presentation is text is matched only with U+FE0F.
  - For each of U+00A9, U+00AE, U+203C, U+2122, U+2764, `1` and `#`: `longest(text, 0, length)` is null.
  - `longest(U+2764 U+FE0F, 0, 2)` is not null, and its row's `name()` equals `"heart"`.
- **`aVetscordEmoteWinsANameOverDiscord_andComesFirst`**: A parsed custom row `<TAB>F400<TAB>vetsheart eyes`, with the real `emoji.tsv`, takes the name `eyes`.
  - `byName("Eyes")` is custom, its `render()` equals U+F400 and its `name()` equals `"vetsheart"`.
  - `rows().get(0)` is custom: vetscord emotes come first.
  - `longest(U+1F440, 0, 2)` is not null and its row is not custom: Discord's eyes still match as Unicode.
- **`aMalformedRowFailsTheWholeParse`**: Each of ten bad documents makes `EmojiTable.parse` throw `IllegalArgumentException`.
  - Two columns; four columns; lowercase hex; a colon inside a name; two spaces between names; a ZWJ sequence whose render is `E000`, outside `U+F000–F3FF`; a custom row whose render is `F000`, outside `U+F400–F5FF`; a custom row with no names; a duplicate sequence; a duplicate name differing only in case (`a` and `A`).
- **`commentsAndBlankLinesAreSkipped`**: A document of a comment, a blank line and a commented-out row parses to no rows.
  - `parse("# a comment\n\n#\tF400\tcommented\n").rows()` is empty.
- **`everyVetscordEmoteRowIsCustom_withItsOwnCodepoint`**: Every row of the shipped `emotes.tsv` is custom and none shares a codepoint with another. It passes with no rows while the file holds only comments.
  - For each row: `custom()` is true, and `renders.add(row.render())` is true.
- **`everyPrivateUseCodepointIsInVetsmodsOwnRange`**: The private-use tripwire.
  - For each real row and each codepoint of its `sequence`: not private use, so chat's private use is never matched.
  - For each drawable row that is not single: its render's first codepoint is in `U+F400–F5FF` for a custom row and `U+F000–F3FF` for any other.
  - Every private-use codepoint of a cell in `emoji.json` is in `U+F000–F3FF`.
- **`vetsmodsRangeMissesThePillsTheSpoilersAndArethusa`**: The range is disjoint from the codecs, referenced by their constants.
  - `CUSTOM_LAST` is below `0xF8FF`, the end of the BMP's private use area, so planes 15 and 16 are never reached.
  - `SEQUENCE_LAST` is below `CUSTOM_FIRST`.
  - For each of `PillCodec.LOWER_ALPHABET_BASE`, `DIGIT_BASE` and `UPPER_ALPHABET_BASE`: the base plus `0x100` is below `SEQUENCE_FIRST`.
  - `SpoilerCodec.SPOILER_START` and `SPOILER_END` are above `CUSTOM_LAST`.
- **`everyGlyphTheTableDrawsHasACell`**: Every codepoint the table renders has a cell.
  - For each row that is not custom and is drawable, and each codepoint of its `render()` other than U+FE0F and the five tones: `cells(emoji.json)` contains it.
- **`theSpaceProviderComesFirst_andDrawsTheSelectorAndTheTonesAsNothing`**: The first provider of `emoji.json` is the space provider.
  - Its `type` equals `"space"`.
  - Each advance key is one codepoint, and the advances map equals U+FE0F and U+1F3FB to U+1F3FF, each at 0.
- **`everySheetsCellsAreEightUnitsWithTheWidthPinned`**: `cells(emoji.json)` is not empty. The geometry assertions are `cells` and `checkCell`'s.
- **`unifontIsTheOnlyFallback_andTheLast`**: The font ends in a reference to Unifont, and has no other.
  - The last provider's `type` equals `"reference"` and its `id` equals `"minecraft:include/unifont"`.
  - The number of `reference` providers equals 1.
- **`everyVetscordEmoteHasACellInTheEmoteFont`**: With no `emote.json`, no custom row exists; with one, it is art only and draws every custom row.
  - With `emote.json` absent: the custom rows equal an empty list.
  - Otherwise: each provider's `type` equals `"bitmap"`, and `cells(emote.json)` contains each row's first render codepoint.
- **`creditsCarryTheWordingTheTermsRequire`**: The credits the three sources' terms require are shipped and mirrored.
  - `retro/credits.txt` contains the headings `Noto Emoji: https://github.com/googlefonts/noto-emoji`, `discord_emoji: https://github.com/xCykrix/discord_emoji` and `Unicode emoji data: https://www.unicode.org/`.
  - It contains `SIL Open Font License, Version 1.1`, `MIT License` and `UNICODE LICENSE V3`.
  - `README.md`, read from the working directory, contains the three headings.

### `EmoteFormatterTest`

Test: [`EmoteFormatterTest.java`](../src/test/java/org/wynnvets/chat/emote/EmoteFormatterTest.java) · Subject: [`EmoteFormatter`](../src/client/java/org/wynnvets/chat/emote/EmoteFormatter.java) and the [`EmoteScanner`](../src/client/java/org/wynnvets/chat/emote/EmoteScanner.java) rules it applies

Over the real `emoji.tsv`: which text becomes a span, a stand-in or a pending segment, which stays text, and how a span is styled. Two patterns are copied from other mods, so a change to either shows here: Wynntils' `END_OF_HEADER_PATTERN` (`.*:\s?`, v5.0.0-beta.1), which a pending segment must not match, and WynnExtras' `HOVER_PLAYER_PATTERN` (`^([A-Za-z0-9_]{3,16})(?:\n|$)`, origin/builder 839aeee), which no hover may match. Helpers: `append(text)` is the children of a root built with `EmoteFormatter.append(root, text, BASE)`, `BASE` being the aqua style; `only(text)` asserts one part; `hover(span)` is its `ShowText` string; `assertSpan(span, text, hover)` checks the text, the `vetsmod:emoji` font, the aqua colour and the hover; `assertText(text)` checks `containsEmote` is false and the run is one literal in `BASE`; `assertStandIn(glyph)` checks it is one codepoint in `U+F000–F3FF`.

- **`aSingleEmojiKeepsItsOwnText_inTheEmojiFontAndTheLinesColour`**: `hi <U+1F642>!` is three parts.
  - There are 3 parts; the first is `hi ` in `BASE`; the second is a span of U+1F642 with the hover `:slight_smile:\nNoto Emoji`; the third is `!`.
- **`aSingleTakesTheSelectorAfterIt`**: U+2B50 U+FE0F is one span of its own text with the hover `:star:\nNoto Emoji`, and U+2764 U+FE0F one with `:heart:\nNoto Emoji`.
- **`aTonedEmojiIsOneSpan_ofItsOwnText`**: U+1F44D U+1F3FC is one span of its own text, hover `:thumbsup_tone2:\nNoto Emoji`.
- **`anyOtherSequenceBecomesOneStandIn`**: ZWJ, flag and keycap sequences draw one stand-in.
  - U+1F468 U+200D U+1F4BB is a stand-in, and a span of `renderOf("man_technologist")` with the hover `:man_technologist:\nNoto Emoji`.
  - The US flag pair is a span of `renderOf("flag_us")` with `:flag_us:\nNoto Emoji`.
  - `1` U+FE0F U+20E3 is a span of `renderOf("one")` with `:one:\nNoto Emoji`, and a stand-in.
- **`aStandaloneTone_whichDiscordHasNoNameFor_isNamedByItsCodepoint`**: A sequence with no Discord name hovers with its codepoints.
  - U+1F3FB is a stand-in whose hover equals `U+1F3FB\nNoto Emoji`.
  - `1` U+20E3 (unqualified) is a span of `renderOf("one")` with the hover `U+0031 U+20E3\nNoto Emoji`.
- **`aTextPresentationCharacterStaysText_untilASelectorFollowsIt`**: `‼ © ® ™` and `❤ 1 # *` are text (`assertText`); U+203C U+FE0F is a span of its own text with the hover `:bangbang:\nNoto Emoji`.
- **`emoticonsStayText`**: `:)`, `:(`, `:D`, `:P`, `;)`, `:'(`, `<3`, `xD` and `:) :(` are each text.
- **`privateUseTextIsUntouched`**: U+F000, U+F3FF, U+F400, U+E001 and U+F600 followed by ` :`, U+F000 and `:` are text.
- **`aKnownTokenBecomesAPendingSegment_whichTheResolverWillDraw`**: `hi :smile: there` is three parts.
  - There are 3 parts, the first `hi `, the last ` there`.
  - The middle part's text equals `:smile:` plus the joiner `MARKER`, its font equals `PENDING_FONT`, its colour is aqua and it has no hover (the resolver gives it one).
  - `EmoteFormatter.emittedAny()` is true.
- **`tokensAreMatchedWhateverTheirCase`**: `:SMILE:` is one part whose text equals `:SMILE:` plus `MARKER`.
- **`anUnknownName_aTimeAndABareColonPairStayText`**: `:notanemote:`, `12:30:45`, `a::b`, `::` and `: smile :` are each text.
- **`aClosingColonReopensTheNextCandidate_andNoWordBoundaryIsNeeded`**: `x:zz:smile:` is two parts.
  - There are 2 parts: `x:zz` as text, then `:smile:` plus `MARKER` in `PENDING_FONT`.
- **`aTokenFoundStartsTheSearchAfresh_soItsClosingColonOpensNothing`**: `a:b:smile:` is three parts, because `:b:` is a Discord name.
  - They are `a`, `:b:` plus `MARKER`, and `smile:`.
- **`aSkinToneTokenFoldsIntoTheTokenBeforeIt`**: `:thumbsup::skin-tone-3:` is one part whose text equals itself plus `MARKER`.
- **`tokensAndUnicodeMix_eachInItsOwnPart`**: U+1F642, `:eyes:`, U+1F642 are three parts, in the emoji font, `PENDING_FONT` and the emoji font.
- **`aNameGetsItsUnicodeEmoji_butNoTokens`**: `EmoteFormatter.appendName` on U+1F642 and `:smile:` gives two parts.
  - The first is a span of U+1F642 with the hover `:slight_smile:\nNoto Emoji`; the second is `:smile:` as text, in `BASE`.
- **`aPendingSegmentDoesNotEndAHeaderForWynntils`**: A pending segment is safe where the bare token is not.
  - `END_OF_HEADER_PATTERN` matches the bare `:eyes:`.
  - For each of `:eyes:`, `:smile:` and `:thumbsup::skin-tone-3:`: the segment's text does not match it.
- **`aColonBeforeAnEmote_goesInAPendingSegment_soNoPartEndsAHeaderForWynntils`**: Cut off before an emote, a part ending in a colon would read as a header's end.
  - For `hey Steve, look: ` then U+1F642 and ` nice`, for `hey Steve, look: :eyes: cool`, and for `hey Steve, look:` then U+1F642: no part's text matches `END_OF_HEADER_PATTERN`.
  - `look: ` then U+1F642 is 3 parts: `look` in `BASE`, `: ` plus `MARKER` in `BASE` with `PENDING_FONT`, and the span of U+1F642 with the hover `:slight_smile:\nNoto Emoji`.
- **`aColonAfterTheLastEmoteStaysAsTheWholeLineWouldHaveIt`**: U+1F642 then ` look:` is 2 parts, the second ` look:` in `BASE`.
- **`noHoverReadsAsAPlayersNameToWynnExtras`**: For U+1F642, U+1F3FB, `1` U+20E3, the ZWJ technologist and U+1F44D U+1F3FC.
  - The hover's `HOVER_PLAYER_PATTERN.matcher(hover).find()` is false, and the hover starts with `:` or `U+`.
- **`aSpanIsNeverBold_sinceABoldGlyphAdvancesFurther`**: In a bold, italic base style, a span is not bold and is still italic.
- **`aRunWithNoEmoteIsOneLiteral_inItsOwnStyle`**: A plain sentence, and the empty string, are text (`assertText`).
- **`theGlyphForTheDumpIsTheRowsRender`**: `EmoteFormatter.glyph(row)` for `man_technologist`.
  - Its text equals the row's `render()`, and its font equals the emoji font.
- **`thePendingFontDrawsTheJoinerAsNothing_andTheRestAsDefault`**: `emote_pending.json` is what `PENDING_FONT` names.
  - `PENDING_FONT` equals `vetsmod:emote_pending`.
  - Every byte of the file is ASCII, so the joiner is an escape.
  - It has two providers; the first is `space` with exactly one advance, `MARKER`, equal to 0; the second is a `reference` to `minecraft:default`.
  - `MARKER` equals U+2060.

### `EmoteResolverTest`

Test: [`EmoteResolverTest.java`](../src/test/java/org/wynnvets/chat/emote/EmoteResolverTest.java) · Subject: [`EmoteResolver`](../src/client/java/org/wynnvets/chat/emote/EmoteResolver.java)

The pending segments `EmoteFormatter` builds become emotes, or plain text again, and every other node is kept as it came, over the real `emoji.tsv`. Lines are built as vetsmod builds them, through `EmoteFormatter.append` into an aqua base, except where a test stands in for what wynnmod or the wrap does to a line first. Helpers: `pending(text)` is a literal of the text plus the joiner in the pending font, `unmarked(text)` the same without the joiner (the first piece of a token the wrap split), `drawn(root)` every node in document order with the style it draws in, `glyph(root)` the one node drawn in the emoji font, and `anyPending(root)` whether any node still draws in the pending font.

- **`aPendingTokenBecomesItsGlyph_inTheLinesColourWithItsHover`**: `hi :smile: there` resolves to `hi <U+1F604> there`.
  - The resolved string equals that; the glyph node's text equals U+1F604, its colour is aqua and its hover equals `:smile:\nNoto Emoji`.
  - `anyPending(resolved)` is false.
- **`aColonKeptApartBeforeAToken_isPlainTextAgain_andTheTokenStillResolves`**: `look: :smile: and look::smile:` resolves to `look: <U+1F604> and look:<U+1F604>`, with nothing pending and no `MARKER` left.
- **`aTokenNoRowDraws_isTextAgain_withoutItsJoiner`**: A pending `:notanemote:` resolves to the text `:notanemote:`, no pending node is left, and the last node's colour is aqua.
- **`aTokenTheWrapSplitAcrossALineBreak_stillResolves_whereItStarts`**: `look `, an unmarked `:smi`, a newline, two spaces and a pending `le: ok` resolve to `look <U+1F604>\n   ok`, with nothing pending.
- **`pendingTextAGapWithoutALineBreakSplits_isNotJoined`**: An unmarked `:smi`, a plain space and a pending `le:` resolve to `:smi le:`, with nothing pending.
- **`segmentsARebuildMerged_eachResolve`**: One pending node holding `:smile:`, the joiner, `:eyes:` and the joiner resolves to U+1F604 U+1F440, with two nodes in the emoji font.
- **`everyOtherNodeIsKeptAsTheSameObject_anObjectIncluded`**: A line of an `AtlasSprite` object, a bold name and `: ` then `:eyes:`.
  - The resolved line's first child is the same object as the sprite, the second the same as the name, and the third the same as the original's third.
- **`aGlyphIsNeverBold_evenInABoldLine`**: In a bold root, the glyph's style is not bold.
- **`aLineWithNothingPendingIsReturnedAsIs_soResolvingTwiceChangesNothing`**: Resolving is idempotent.
  - `resolve(plain)` is the same object as `plain`, a literal with no emote.
  - `resolve(once)` is the same object as `once`, where `once` is the resolved `hi :smile: and <U+1F642>`.
- **`aSegmentWynnmodReplaced_isLeftAlone`**: A first child in the `wynnmod:texture` font and ` and :eyes:` appended.
  - The resolved first child is the same object, and the string ends with U+1F440.
- **`aSkinToneTokenDrawsTheTonedEmoji`**: `:thumbsup::skin-tone-3:` resolves to a glyph node of U+1F44D U+1F3FD with the hover `:thumbsup::skin-tone-3:\nNoto Emoji`.
- **`aSequenceTokenDrawsItsStandIn`**: `:man_technologist:` resolves to a glyph node equal to that row's `render()`.

## `org.wynnvets.chat.rewriter`

### `EncourageUpdateRewriterTest`

Test: [`EncourageUpdateRewriterTest.java`](../src/test/java/org/wynnvets/chat/rewriter/EncourageUpdateRewriterTest.java) · Subject: [`EncourageUpdateRewriter`](../src/client/java/org/wynnvets/chat/rewriter/EncourageUpdateRewriter.java)

`EncourageUpdateRewriter.announcedVersion` decides for both entry points, the guild channel's and the relay's, whether a line is a staff `/encourage` broadcast, and gives the version it announces. The suite pins both wordings, the text as a relayed frame carries it and as Wynncraft wraps it, and that the whole line must match. `CURRENT` is the broadcast `/encourage 1.2.6` sends.

- **`aRelayedBroadcastGivesItsVersion`**: The one-line text a relayed frame carries.
  - `announcedVersion(CURRENT)` equals `"1.2.6"`.
- **`theEarlierWordingGivesItsVersion`**: The wording older builds send.
  - `announcedVersion` of the earlier wording for 0.9.4 equals `"0.9.4"`.
- **`aWrappedBroadcastGivesItsVersionWhetherOrNotTheWrapKeptTheSpace`**: A newline and Wynncraft's continuation prefix in place of one space, and after another.
  - `announcedVersion` of `CURRENT` wrapped at both places equals `"1.2.6"`.
- **`aLineThatOnlyQuotesTheBroadcastIsNotOne`**: Text before or after the broadcast, and an ordinary line.
  - `announcedVersion("look: " + CURRENT)`, `announcedVersion(CURRENT + " lol")` and `announcedVersion("hello")` are null.

## `org.wynnvets.chat.spoiler`

### `SpoilerCodecTest`

Test: [`SpoilerCodecTest.java`](../src/test/java/org/wynnvets/chat/spoiler/SpoilerCodecTest.java) · Subject: [`SpoilerCodec`](../src/client/java/org/wynnvets/chat/spoiler/SpoilerCodec.java)

`SpoilerCodec` converts Discord-style `||spoiler||` text to and from a private-use encoding (start U+F600, end U+F601, direct chars at U+F602 and up, an escape at U+F700 followed by three base-254 digits) wrapped in a visible `[Spoiler: ...]` label. The suite pins detection, the wire form of an encoded block, the encode/decode round trip for ASCII, high-codepoint and CJK content, and the hardening rules: banned characters are stripped on both encode and decode, and the decoder drops any escape that could not have come from the encoder. Every private-use fixture is written as a `\u` escape, and expectations are given on the encoded form where a round trip alone would pass without the encode-side strip.

- **`containsPipeSpoiler_nullEmptyAndNoMarker`**: `null`, `""`, plain text and an unterminated `"|| not a real spoiler"` all return `false`.
  - `SpoilerCodec.containsPipeSpoiler(null)` is false.
  - `SpoilerCodec.containsPipeSpoiler("")` is false.
  - `SpoilerCodec.containsPipeSpoiler("plain text")` is false.
  - `SpoilerCodec.containsPipeSpoiler("|| not a real spoiler")` is false (only one `||`, no closing pair).
- **`containsPipeSpoiler_singleAndMultiple`**: `"hello ||world||"` and `"||a|| and ||b||"` both return `true`.
  - `SpoilerCodec.containsPipeSpoiler("hello ||world||")` is true.
  - `SpoilerCodec.containsPipeSpoiler("||a|| and ||b||")` is true.
- **`containsEncodedSpoiler_requiresBothDelimiters`**: `null`, empty, plain text, start-only and end-only return `false`; a start marker followed by content and an end marker returns `true`.
  - `SpoilerCodec.containsEncodedSpoiler(null)` is false.
  - `SpoilerCodec.containsEncodedSpoiler("")` is false.
  - `SpoilerCodec.containsEncodedSpoiler("plain")` is false.
  - `containsEncodedSpoiler(onlyStart)` is false, where `onlyStart` is `"x" + SPOILER_START + "y"` (SPOILER_START is U+F600, no end delimiter).
  - `containsEncodedSpoiler(onlyEnd)` is false, where `onlyEnd` is `"x" + SPOILER_END + "y"` (SPOILER_END is U+F601, no start delimiter).
  - `containsEncodedSpoiler(both)` is true, where `both` is `SPOILER_START + 'A' + SPOILER_END`.
- **`encodeSpoilers_passesThroughWhenNoMarkers`**: `null` returns `null`, the empty string returns the same reference, and text without markers is returned equal.
  - `SpoilerCodec.encodeSpoilers(null)` is the same instance as null (returns null).
  - `encodeSpoilers(empty)` is the same instance as `empty`, the `""` literal passed in.
  - `encodeSpoilers(plain)` equals `plain`, where `plain` is `"no markers here"`.
- **`encodeSpoilers_wrapsContentWithVisiblePrefix`**: Encoding `"a ||x|| b"` gives the exact wire form, written numerically: the visible wrapper around U+F600, `x` encoded directly, and U+F601.
  - `SpoilerCodec.encodeSpoilers("a ||x|| b")` equals `"a [Spoiler: "` + U+F600 + U+F67A + U+F601 + `"] b"`, where U+F67A is U+F602 + 0x78 (`x`).
- **`isSpoilerCodePoint_coversABlockAndNothingOutsideIt`**: Every codepoint of an encoded block is a spoiler codepoint. The content is U+0000, `x`, U+00FD (the ends of the direct range) and U+4E2D, which takes an escape.
  - The block is 9 chars long: two delimiters, three direct, four for the escape.
  - `isSpoilerCodePoint(0xF5FF)` and `isSpoilerCodePoint(0xF701)` are false.
- **`roundTrip_simpleAsciiSpoiler`**: `"||hello||"` decodes back to itself after `encodeSpoilers` then `decodeToDiscord`.
  - `decodeToDiscord(encodeSpoilers("||hello||"))` equals `"||hello||"`.
- **`roundTrip_multipleSpoilersPreservesSurroundingText`**: `"before ||a|| middle ||bb|| end"` round-trips unchanged, keeping the text between and around the blocks.
  - `decodeToDiscord(encodeSpoilers("before ||a|| middle ||bb|| end"))` equals `"before ||a|| middle ||bb|| end"`.
- **`decodeContent_emptyReturnsEmpty`**: `decodeContent("")` and `decodeContent(null)` both return `""`.
  - `SpoilerCodec.decodeContent("")` equals `""`.
  - `SpoilerCodec.decodeContent(null)` equals `""`.
- **`decodeContent_truncatedEscapeIsDroppedAlone`**: An escape (U+F700) with fewer than three digits after it is skipped by itself, so what follows it still decodes.
  - `SpoilerCodec.decodeContent` of U+F700 alone equals `""`.
  - `SpoilerCodec.decodeContent` of U+F700 then U+F643 equals `"A"`: U+F643 is a direct `A`.
- **`decodeToDiscord_stripsVisibleWrapper`**: Encoding `"plain ||spoil||"` and decoding gives exactly `"plain ||spoil||"`, with no `[Spoiler: ` wrapper left.
  - `decoded` (= `decodeToDiscord(encodeSpoilers("plain ||spoil||"))`) does not contain `SpoilerCodec.WRAPPER_PREFIX` (is false).
  - `decoded` equals `"plain ||spoil||"`.
- **`roundTrip_highCodepointViaEscapePath`**: `"||ÿ||"` (U+00FF, above the direct range) round-trips through the escape encoding.
  - `decodeToDiscord(encodeSpoilers("||" + U+00FF + "||"))` equals `"||" + U+00FF + "||"` (U+00FF is 255, above DIRECT_MAX 253, so uses the escape encoding).
- **`encodeSpoilers_dropsTheHardSetBeforeEncoding`**: Hard banned characters inside a spoiler leave no raw char, direct encoding or escape in the encoded output, and decode to `"||okok||"`.
  - `encoded` (= `encodeSpoilers("||ok" + U+00C1 + U+E07E + U+E080 + U+E086 + "ok||")`) does not contain U+00C1 (is false).
  - `encoded` does not contain U+F6C3 (the direct encoding of U+00C1) (is false).
  - `encoded` does not contain U+F700 (the ESCAPE char, which would encode the other hard chars) (is false).
  - `decodeToDiscord(encoded)` equals `"||okok||"`.
- **`encodeSpoilers_dropsTheSoftSetBeforeEncoding`**: Soft banned characters (a pill letter and `§`) are stripped on encode: the encoded string equals that of the clean input, not merely the decoded one.
  - `encodeSpoilers("||ok" + U+E041 + U+00A7 + "ok||")` equals `encodeSpoilers("||okok||")`, i.e. the soft-set chars are stripped before encoding.
  - `decodeToDiscord(encoded)` equals `"||okok||"`.
- **`encodeSpoilers_allBannedContentLeavesAnEmptyBlock`**: A spoiler containing only a banned char encodes to an adjacent start and end marker and decodes to `"||||"`.
  - `encoded` (= `encodeSpoilers("||" + U+00C1 + "||")`) contains `"" + SPOILER_START + SPOILER_END` (U+F600 immediately followed by U+F601), an empty encoded block (is true).
  - `decodeToDiscord(encoded)` equals `"||||"`.
- **`decodeContent_handWrittenBlocksCannotProduceAHardChar`**: Direct and escape encodings of hard banned characters, and printable ASCII after an escape that once wrapped to them, all decode to `""`.
  - `decodeContent(U+F6C3)` equals `""` (U+F6C3 is the direct encoding of hard char U+00C1, which is dropped).
  - `decodeContent(U+F700 U+F646 U+F6E3 U+F602)` equals `""` (escape with digits 68, 225, 0 = U+E080, a hard char).
  - `decodeContent` equals `""` for each of two hand-written strings: U+F700 followed by ASCII `d`, `"`, `Z`; and U+F700 followed by ASCII `!`, `|`, `(` (ASCII after the escape is outside the digit range, so the escape is dropped).
- **`decodeContent_dropsASoftGlyphReachedByEscape`**: An escape that decodes to the soft-banned U+E041 yields `""`.
  - `decodeContent(U+F700 U+F607 U+F6E3 U+F602)` equals `""` (escape with digits 5, 225, 0 = U+E041, a soft-set glyph, which is dropped).
- **`decodeContent_dropsAnEscapeWithAnOutOfRangeDigitWhole`**: An escape with a digit below U+F602 is dropped as four units and the following `A` survives.
  - `decodeContent(U+F700 "x" U+F602 U+F602 U+F643)` equals `"A"`: the escape and its out-of-range first digit `x` (below U+F602) are dropped, then U+F643 decodes to `A`.
- **`decodeContent_digitRangeEdges`**: Digits just outside the range (254 and -1) drop the escape whole while the trailing `A` stays; digit 253 is accepted and decodes to U+01FB.
  - `decodeContent(U+F700 U+F700 U+F602 U+F602 U+F643)` equals `"A"` (first digit U+F700 = digit 254, just out of range, escape dropped whole; trailing U+F643 decodes to `A`).
  - `decodeContent(U+F700 U+F601 U+F602 U+F602 U+F643)` equals `"A"` (first digit U+F601 = digit -1, just out of range, escape dropped whole; trailing U+F643 decodes to `A`).
  - `decodeContent(U+F700 U+F6FF U+F602 U+F602)` equals the one-char string U+01FB: digit 253 is the top of the range, 254 + 253 = U+01FB.
- **`decodeContent_dropsAnEscapeAboveUffffWholeNotUnitByUnit`**: An escape whose in-range digits sum past U+FFFF drops all four units, so only the following `A` remains rather than three stray U+00FD chars.
  - `decodeContent(U+F700 U+F6FF U+F6FF U+F6FF U+F643)` equals `"A"`: an escape with all three digits in range but value above U+FFFF is dropped as all four units, not leaving three U+00FD chars.
- **`roundTrip_highestBmpCharStillDecodes`**: A spoiler holding U+FFFF round-trips, showing the largest value an escape may carry still decodes.
  - `decodeToDiscord(encodeSpoilers("||" + U+FFFF + "||"))` equals `"||" + U+FFFF + "||"` (the largest value an escape can carry, digits 3, 3, 1).
- **`roundTrip_dropsASupplementaryUnassignedGlyph`**: An unassigned glyph in plane 12 (U+CFFFC) inside a spoiler is dropped by the encoder, and the round trip yields the clean text.
  - `encoded` = `encodeSpoilers("||a" + U+CFFFC + "b||")` (U+CFFFC written as the surrogate pair DAFF DFFC) equals `encodeSpoilers("||ab||")`: the encoder dropped it (the decoder would too, so only this pins the encode side).
  - `decodeToDiscord(encoded)` equals `"||ab||"`.
- **`roundTrip_keepsAnEmojiNewerThanTheJdk`**: U+1FA8A, a Unicode 17 emoji unassigned to JDK 25, round-trips unchanged.
  - `decodeToDiscord(encodeSpoilers("||ok " + U+1FA8A + "||"))` equals the input; U+1FA8A is built from its code point, not typed as an escape.
- **`roundTrip_keepsAnEmoji`**: An assigned supplementary character, the emoji U+1F600, round-trips unchanged.
  - `decodeToDiscord(encodeSpoilers("||ok " + U+1F600 + "||"))` equals the input.
- **`roundTrip_dropsALoneSurrogate`**: An unpaired high surrogate is dropped by the encoder, and the round trip yields the clean text.
  - `encoded` = `encodeSpoilers("||a" + U+D83D + "b||")` equals `encodeSpoilers("||ab||")`.
  - `decodeToDiscord(encoded)` equals `"||ab||"`.
- **`decodeContent_dropsAPrivateUseGlyphSpelledByTwoEscapes`**: Two escapes that spell the surrogate pair of U+F0000 (plane 15 private use), as another encoder could write them, decode to nothing; the `A` after them stays.
  - `decodeContent(ESC + digits 58, 220, 0 + ESC + digits 186, 220, 0 + "A"'s direct char)` equals `"A"` (ESC is U+F700; digit n is U+F602 + n).
- **`roundTrip_cjkCharacterViaEscapePath`**: `"||中||"` round-trips through the multi-digit escape path.
  - `decodeToDiscord(encodeSpoilers("||" + U+4E2D + "||"))` equals `"||" + U+4E2D + "||"` (CJK character U+4E2D, multi-digit base-254 escape path).

## `org.wynnvets.commands`

### `CautionCommandsTest`

Test: [`CautionCommandsTest.java`](../src/test/java/org/wynnvets/commands/CautionCommandsTest.java) · Subject: [`CautionCommands`](../src/client/java/org/wynnvets/commands/CautionCommands.java)

A staff commit whose socket was lost, or that got no reply in time, may still have landed, so its line says to check before retrying rather than "failed". The suite pins `unknownOutcomeLine`, the pure text of that line, the guild command an eject sends (`ejectCommand`), and `NameMismatch.differs`, which has it put to the player instead when the server names someone else.

- **`aCautionOrWarningWithAnUnknownOutcomeSaysToCheckBeforeRetrying`**: The cause is bracketed and the line ends "before retrying".
  - `unknownOutcomeLine("warning", "Steve", "connection lost")` equals `[warning] Outcome unknown (connection lost) - run /wv check Steve before retrying`.
  - `unknownOutcomeLine("caution", "Steve", "no reply")` equals `[caution] Outcome unknown (no reply) - run /wv check Steve before retrying`.
- **`anEjectWithAnUnknownOutcomeSaysToActByHand`**: For an eject the line ends with the instruction to act by hand, since nothing is dispatched.
  - `unknownOutcomeLine("eject", "Steve", "no reply")` equals `[eject] Outcome unknown (no reply) - run /wv check Steve; if it went through, kick or demote them yourself`.
- **`anEjectSendsTheGuildCommandTheServerSuggestsOrNone`**: The two suggestions this build knows, and one it does not.
  - `ejectCommand("kick", "Steve")` equals `gu kick Steve`.
  - `ejectCommand("demote", "Steve")` equals `gu rank Steve recruit`.
  - `ejectCommand("promote", "Steve")` is null.
- **`onlyAnotherNameIsPutToThePlayer`**: The same name in another case is the same player; any other text is not known to be.
  - `differs("steve", "Steve")` is false.
  - `differs("Steve", "Alex")`, `differs("OldName", "NewName")` and `differs` of a UUID and `Steve` are true.

### `CommandCompletionSyncTest`

Test: [`CommandCompletionSyncTest.java`](../src/test/java/org/wynnvets/commands/CommandCompletionSyncTest.java) · Subject: [`CommandCompletionSync`](../src/client/java/org/wynnvets/commands/CommandCompletionSync.java)

Tab completion reads a copy of the client tree that Fabric took at the last command-tree packet, leaving out each node whose gate failed then. The suite pins `isStale`, the walk that decides the copy needs rebuilding: it reports a node whose gate opened or closed since the copy, at any depth, and passes a copy that matches. Each copy is built by hand, and the source is a plain `Object` that no gate reads. Two helpers build the trees: `tree(gatePasses)` is the client tree `wv → open, gated` with only `gated` gated, and `copy(children…)` is `wv` with a childless literal per name.

- **`aCopyThatMatchesTheGatesIsNotStale`**: A copy holding exactly the nodes whose gates pass is current, whether the gate passes or fails.
  - `isStale(tree(true), copy("open", "gated"), SOURCE)` is false.
  - `isStale(tree(false), copy("open"), SOURCE)` is false.
- **`aGateThatOpenedSinceTheCopyMakesItStale`**: The reported bug's shape: the gate passes now but the copy left the node out.
  - `isStale(tree(true), copy("open"), SOURCE)` is true.
- **`aGateThatClosedSinceTheCopyMakesItStale`**: The gate fails now but the copy still holds the node.
  - `isStale(tree(false), copy("open", "gated"), SOURCE)` is true.
- **`theWalkReachesNestedGatesButNotBelowANodeTheCopyLacks`**: The client tree is `wv → outer → inner` beside `wv → closed → below`, where `closed` always fails its gate. A copy missing `inner` is stale; one holding it is current, though neither holds `closed` or `below`, since the walk does not descend under a node the copy lacks.
  - `isStale(nested, copyWithoutInner, SOURCE)` is true, where `copyWithoutInner` is `wv → outer`.
  - `isStale(nested, copyWithInner, SOURCE)` is false, where `copyWithInner` is `wv → outer → inner`.

### `CommandRegistryTest`

Test: [`CommandRegistryTest.java`](../src/test/java/org/wynnvets/commands/CommandRegistryTest.java) · Subject: [`CommandRegistry`](../src/client/java/org/wynnvets/commands/CommandRegistry.java)

`CommandRegistry.register` builds the whole client command tree, `/motd` and `/wv` with every subtree, and Fabric runs it on every login for every user, whatever their tier or debug setting. The suite is that "does not crash for every user on join" bar: it builds the tree into a fresh `CommandDispatcher` as Fabric does, with `null` for the `registryAccess` argument, which `register` does not read, and checks that `/wv` holds the subtrees other classes build and that `/wv debug tree` holds its two harnesses. No command is run; building the tree reads only the suggestion providers it attaches, since a method reference or lambda does not initialise the class it names until it runs. It is the only test of the debug subtrees, which get no other JUnit.

- **`theWholeTreeBuildsWithEachDelegatedSubtree`**: `register` builds without throwing, and the root holds `/motd` and `/wv`, `/wv` holds `debug`, `distribute`, `laurels`, `retro` and `extras`, and `/wv debug tree` holds `anni` and `retro`.
  - `dispatcher.getRoot().getChild("motd")` is not null, where `dispatcher` is the `CommandDispatcher` that `CommandRegistry.register(dispatcher, null)` filled.
  - `wv`, which is `dispatcher.getRoot().getChild(CommandRegistry.WV)` (`"wv"`), is not null.
  - For each `subtree` in `debug`, `distribute`, `laurels`, `retro`, `extras`: `wv.getChild(subtree)` is not null.
  - `tree`, which is `wv.getChild("debug").getChild("tree")`, is not null.
  - `tree.getChild("anni")` is not null.
  - `tree.getChild("retro")` is not null.

### `HelpCommandsTest`

Test: [`HelpCommandsTest.java`](../src/test/java/org/wynnvets/commands/HelpCommandsTest.java) · Subject: [`HelpCommands`](../src/client/java/org/wynnvets/commands/HelpCommands.java)

`HelpCommands` builds the chat components for the `/wv help` index and each per-command detail page, with gates and the viewer's access level passed in as parameters. The suite pins each page as a component tree: sibling count, each sibling's exact text, colour and bold flag, so that merging or splitting adjacent same-styled appends fails even when the rendered text is identical. It also pins which index rows each gate combination shows, and the colour of the `Requires:` footer for each `Access` state. Helper methods (`assertPage`, `rowsOf`, `expectedRows`, `assertRequirement`) rebuild rows from the tree and restate the expected row order independently of production code.

Asserting helpers:

- **`assertPage`**: Takes a built page (`MutableComponent`) and an ordered list of expected siblings, each (colour `ChatFormatting`, bold flag, text); `sib` is non-bold and `boldSib` is bold. Asserts the page has exactly that many siblings (`page.getSiblings().size()` equals the expected count), then for each index i: sibling i's `getString()` equals the expected text, its style colour value equals the expected `ChatFormatting`'s colour value, and its `getStyle().isBold()` equals the expected bold flag.
- **`assertRequirement`**: Takes a page, an expected `ChatFormatting` colour, an expected label and a context string. Asserts the last sibling of the page (`getSiblings().getLast()`) has `getString()` equal to the label and a style colour value equal to the expected colour's colour value.

Tests:

- **`helpPage_withEveryGateTrue_pinsItsThirtyNineSiblings`**: With all six gates true, the index page matches the expected sibling tree, including bold gold heading, gray hint, yellow command and gold argument runs, and gray descriptions.
  - `HelpCommands.buildHelp(true, true, true, true, true, true)` has exactly 39 siblings, all non-bold except the first, in this order (colour: text; trailing `\n` is part of the text): GOLD bold `Commands\n`; GRAY `Use /wv help <command> for details on a specific command.\n\n`; then command rows, each a YELLOW command then GRAY description: `/wv help` / ` - Show this help message\n`; `/wv anni` / ` - Show anni timer; /wv help anni for modes & RSVP\n`; `/wv config ` + GOLD `[<key> [<value>]]` + GRAY ` - View or change mod settings\n`; `/wv motd` / ` - Show the message of the day\n`; `/wv retro ` + GOLD `[on|off|parts|only]` + GRAY ` - Show Wynncraft in 2013 Minecraft art\n`; `/wv list` / ` - Show online guild members\n`; `/wv list ` + GOLD `<xp|graids>` + GRAY ` - Rank members by all-time guild XP or raids\n`; `/wv list world` / ` - Show online members by world\n`; `/wv staff` / ` - Show online stewards\n`; `/wv distribute ` + GOLD `<name|@selector> <type> <count>` + GRAY ` - Send guild rewards (Chief/Owner)\n`; `/wv return` / ` - Show info about this week's event\n`; `/wv line ` + GOLD `<church|scrap|bat|hegea|lighthouse>` + GRAY ` - Toggle gxp boundary lines\n`; `/wv check ` + GOLD `<player>` + GRAY ` - Look up a potential recruit's info\n`; `/wv laurels ` + GOLD `<update|return>` + GRAY ` - Manage the vets laurels\n`; `/wv debug` / ` - Diagnostics & debug tools` (last row has no trailing newline).
- **`helpPage_withNoGate_pinsItsSixteenSiblings`**: With all gates false, only the heading, hint, `help`, `anni`, `config`, `motd`, `retro` and `debug` rows remain, each with exact text and colour.
  - `HelpCommands.buildHelp(false, false, false, false, false, false)` has exactly 16 siblings: GOLD bold `Commands\n`; GRAY `Use /wv help <command> for details on a specific command.\n\n`; YELLOW `/wv help` + GRAY ` - Show this help message\n`; YELLOW `/wv anni` + GRAY ` - Show anni timer\n`; YELLOW `/wv config ` + GOLD `[<key> [<value>]]` + GRAY ` - View or change mod settings\n`; YELLOW `/wv motd` + GRAY ` - Show the message of the day\n`; YELLOW `/wv retro ` + GOLD `[on|off|parts|only]` + GRAY ` - Show Wynncraft in 2013 Minecraft art\n`; YELLOW `/wv debug` + GRAY ` - Diagnostics & debug tools`. No list, list rankings, list world, staff, distribute, return, line, check or laurels rows.
- **`gateMatrix_allSixtyFourCombinationsProduceTheirExactRowSet`**: For every combination of the six gates, the ordered command rows equal an independently restated list, so regrouping rows by gate fails.
  - For each `mask` from 0 to 63 (bits 1, 2, 4, 8, 16, 32 give `anniTools`, `unlocked`, `staff`, `staffOfAnyGuild`, `featuresEnabled`, `confirmedStaff`, in `buildHelp`'s parameter order, so all 64 combinations): `rowsOf(buildHelp(...))` equals `expectedRows(...)` of the last five; `anniTools` changes only a row's text. `rowsOf` collects each YELLOW sibling's text and appends a directly-following non-bold GOLD argument run to the same row. `expectedRows` is, in order: `/wv help`, `/wv anni`, `/wv config [<key> [<value>]]`, `/wv motd`, `/wv retro [on|off|parts|only]`, then `/wv list` and `/wv list <xp|graids>` if `unlocked`, `/wv list world` if `staff`, `/wv staff` if `unlocked`, `/wv distribute <name|@selector> <type> <count>` if `staffOfAnyGuild`, `/wv return` and `/wv line <church|scrap|bat|hegea|lighthouse>` if `featuresEnabled`, `/wv check <player>` and `/wv laurels <update|return>` if `confirmedStaff`, then `/wv debug`.
- **`anniRowPointsAtTheAnniPageOnlyWithAnniTools`**: The `/wv anni` row points at `/wv help anni` for the modes and RSVP exactly when `anniTools` is true, whatever the other gates say.
  - For each `mask` from 0 to 63 (as the gate matrix): the sibling after the YELLOW `/wv anni` head is ` - Show anni timer; /wv help anni for modes & RSVP\n` when bit 1 (`anniTools`) is set, else ` - Show anni timer\n`.
- **`helpConfigPage_pinsItsNineteenSiblings`**: The config options page matches its exact tree, and its last row is a yellow key followed by two separate gray appends with no trailing newline.
  - `HelpCommands.buildHelpConfig()` has exactly 19 siblings: GOLD bold `Config Options\n`; GRAY `Toggle with /wv config <key> <default|true|false>.\nThese are the common toggles; /wv config lists every key.\n\n`; then seven YELLOW key (`legacyItemHighlighting\n`, `printMOTD\n`, `printANNI\n`, `printBridgeMessages\n`, `showSupporterGlints\n`, `colorBlindMode\n`, `handleSpoilers\n`), each followed by one GRAY description starting with two spaces and ending `\n` (highlights old items in inventory; auto-print the message of the day on join; auto-print the annihilation timer on join (Returners members only); show bridge messages incl. discord, queue, waitlist and honourary chats; supporter animated gradient glints on nametags, chat pills and /wv list; higher-contrast colour pair for supporter glints for red/green colour-blind users; encode ||spoiler|| markers in /g and /wg and render as hoverable labels); last row YELLOW `moreReliableGuildCheck\n` followed by two separate GRAY siblings, `  Run /gu stats on world join to detect your membership,` and ` instead of relying solely on Wynntils (it can lag on join)`, neither ending in a newline.
- **`helpCheckPage_pinsItsFiveSiblings`**: The `/wv check` page, built with `CONFIRMED` access, matches its tree and ends with an aqua `Staff` requirement.
  - `buildHelpCheck(Access.CONFIRMED)` has exactly 5 siblings: YELLOW `/wv check `; GOLD `<player>\n`; GRAY `Look up someone's vets membership and client status.\n`; GRAY `Requires: `; AQUA `Staff`.
- **`helpLaurelsPage_pinsItsNineSiblings`**: The `/wv laurels` page, built with `CONFIRMED` access, lists its three commands and ends with an aqua `Staff` requirement.
  - `buildHelpLaurels(Access.CONFIRMED)` has exactly 9 siblings: YELLOW `/wv laurels update\n`; GRAY `Read what only a game client can see, for the laurels the server cannot work out itself, and upload it. Returners guild only.\n`; YELLOW `/wv laurels return ` + GOLD `<1|2|3> <player>\n`; GRAY `Put a player on a place of the weekly return podium.\n`; YELLOW `/wv laurels return clear\n`; GRAY `Empty the weekly return podium.\n`; GRAY `Requires: `; AQUA `Staff`.
- **`helpReturnPage_pinsItsFourSiblings`**: The `/wv return` page matches its tree and ends with an aqua `Returners guild member` requirement.
  - `buildHelpReturn(Access.CONFIRMED)` has exactly 4 siblings: YELLOW `/wv return\n`; GRAY `Display information about this week's event.\n`; GRAY `Requires: `; AQUA `Returners guild member`.
- **`helpStaffPage_pinsItsFourSiblings`**: The `/wv staff` page matches its tree and ends with an aqua `Unlocked` requirement.
  - `buildHelpStaff(Access.CONFIRMED)` has exactly 4 siblings: YELLOW `/wv staff\n`; GRAY `Show a list of currently online stewards.\n`; GRAY `Requires: `; AQUA `Unlocked`.
- **`helpListPage_pinsItsEightSiblings`**: The `/wv list` detail page matches its tree, headed `"/wv list\n"`, with the rankings row ending on a dark gray clarification and an aqua veteran requirement.
  - `buildHelpList(Access.CONFIRMED)` has exactly 8 siblings: YELLOW `/wv list\n`; GRAY `Show online Returners members and some basic info about them.\n`; YELLOW `/wv list ` + GOLD `<xp|graids>\n`; GRAY `Rank the guild's members by all-time guild XP or guild raids, like /gu list.\n`; DARK_GRAY `XP counts every stint in the guild, so it can be higher than /gu list's.\n`; GRAY `Requires: `; AQUA `Veteran (Returners, waitlist, or honourary)`.
- **`helpMotdPage_pinsItsFourSiblings`**: The `/wv motd` page matches its tree, including the note that it is also a standalone `/motd`, with a white public requirement.
  - `buildHelpMotd()` has exactly 4 siblings: YELLOW `/wv motd\n`; GRAY `Show the message of the day. Also available as a standalone /motd command.\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpAnniPage_unauthenticated_pinsItsSevenSiblings`**: Unauthenticated, the `/wv anni` page lists the timer and the three modes, with no rsvp row, and ends with a white `None (public)` requirement.
  - `buildHelpAnni(false)` has exactly 7 siblings: YELLOW `/wv anni\n`; GRAY `Show how long until the next annihilation event, if one has been announced.\n`; YELLOW `/wv anni ` + GOLD `<silent|passive|aggressive>\n` + GRAY `Set your anni mode: silent turns anni features off, passive suits folks experienced at attending vets-annis, and aggressive suits folks attending their first.\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpAnniPage_authenticated_pinsItsTenSiblings`**: Authenticated, the rsvp row follows the modes and the footer stays public.
  - `buildHelpAnni(true)` has exactly 10 siblings: the first five of the unauthenticated page; YELLOW `/wv anni rsvp ` + GOLD `<hard|soft|revoke>\n` + GRAY `Send a hard or soft RSVP for the next anni, or revoke yours.\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpLinePage_pinsItsFiveSiblings`**: The `/wv line` page matches its tree, including the long gray description naming each territory option, and an aqua `Returners guild member` requirement.
  - `buildHelpLine(Access.CONFIRMED)` has exactly 5 siblings: YELLOW `/wv line `; GOLD `<church|scrap|bat|hegea|lighthouse>\n`; one GRAY description ending `\n` (toggle rendering of territory boundary lines for the specified territory, naming "church" (Witness Church - Forest of Eyes), "scrap" (Scrapyard - Corkus Sea Cove), "bat" (Batcave - Royal Barracks), "hegea" (Training Grounds - Fort Hegea) and "lighthouse" (Lighthouse - Contested District), to pick which boundaries to show); GRAY `Requires: `; AQUA `Returners guild member`.
- **`helpRetroPage_pinsItsSeventeenSiblings`**: The `/wv retro` page lists its six commands, the `on` row ending on a dark-gray clarification, and ends with a white public requirement.
  - `buildHelpRetro()` has exactly 17 siblings: YELLOW `/wv retro on\n`; GRAY `Draw Wynncraft in 2013 Minecraft art: blocks, items and mobs get their old look, and each weapon class, armour piece and tool shows as a vanilla item.\n`; DARK_GRAY `Built from your own game files and bundled art whenever resources reload. Also switches some Wynntils settings.\n`; YELLOW `/wv retro off\n`; GRAY `Go back to Wynncraft's own textures and your Wynntils settings.\n`; YELLOW `/wv retro\n`; GRAY `Show whether retro textures are on, and the parts that are off.\n`; YELLOW `/wv retro parts\n`; GRAY `List the parts of retro, each on or off.\n`; YELLOW `/wv retro parts ` + GOLD `<part|all> <on|off>\n`; GRAY `Turn one part, or all of them, on or off. A part off stays Wynncraft's.\n`; YELLOW `/wv retro only ` + GOLD `<part>\n`; GRAY `Turn one part on and every other off.\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpDebugPage_pinsItsEighteenSiblings`**: The `/wv debug` page matches its tree, including the dark-gray pointer line that belongs to no row and a white public requirement.
  - `buildHelpDebug()` has exactly 18 siblings: YELLOW `/wv debug\n`; GRAY `Run diagnostics and dump mod state to chat and log.\n\n`; GOLD `Subcommands:\n`; four subcommand rows of YELLOW head + GOLD args + GRAY description: `/wv debug ` `<boolean>` ` - Toggle debug logging\n`; `/wv debug set ` `<key> <value>` ` - Manage debug config keys\n`; `/wv debug trigger ` `<action>` ` - Run a one-shot debug action\n`; `/wv debug tree ` `<subsystem>` ` - Open a subsystem-specific debug tree (anni or retro)\n\n`; DARK_GRAY `Use /wv help debug <set|trigger> for details.\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpDebugSetPage_pinsItsEighteenSiblings`**: The `/wv debug set` page matches its tree; the `itemDump` row is a yellow head, a gray line and a dark-gray continuation, not flattened to gray.
  - `buildHelpDebugSet()` has exactly 18 siblings: YELLOW `/wv debug set `; GOLD `[<key> [<value>]]\n`; GRAY `Manage debug-only configuration keys.\n\n`; GOLD `Usage:\n`; three usage rows: YELLOW `/wv debug set` + GRAY ` - List all debug config keys and their values\n`; YELLOW `/wv debug set ` + GOLD `<key>` + GRAY ` - Show the current value of a key\n`; YELLOW `/wv debug set ` + GOLD `<key> <true|false>` + GRAY ` - Set a debug key to true or false\n\n`; GOLD `Available keys:\n`; YELLOW `itemDump`; GRAY ` - Dump an item's full component tree\n`; DARK_GRAY `  When on, press numpad + while hovering it\n`; GRAY `Requires: `; WHITE `None (public)`.
- **`helpDebugTriggerPage_pinsItsFortyFourSiblings`**: The `/wv debug trigger` page lists all nine actions; each has a gray description then dark-gray clarification, and long lines wrap into extra fragments of the same colour.
  - `buildHelpDebugTrigger()` has exactly 44 siblings: YELLOW `/wv debug trigger `; GOLD `<action>\n`; GRAY `Run a one-shot debug action.\n\n`; GOLD `Actions:\n`; then nine actions, each YELLOW name line then GRAY description then DARK_GRAY clarification, with wrapped lines as separate siblings: `charDump\n` / GRAY `  Render PUA characters U+E001`, an en dash (U+2013), then `U+E040 in chat.\n` / two DARK_GRAY (`  Drawn as badge-style sequences in the resource\n`, `  pack's chat/prefix font.\n`); `forceChecks\n` / two GRAY (`  Force a re-check of guild membership, rank,\n`, `  and staff status.\n`) / three DARK_GRAY (`  Reports guild and staff state to chat, then\n`, `  re-runs /gu rank and /gu stats, skipping\n`, `  either if one is already in flight.\n`); `tabDump\n` / GRAY `  Dump the raw tab list to chat.\n` / two DARK_GRAY (`  Split into labelled columns, then shows the\n`, `  parsed guild members.\n`); `bossBarsDump\n` / GRAY `  Dump the boss bars on screen to chat.\n` / two DARK_GRAY (`  Order, id, name, colour, overlay and progress\n`, `  of each, with vetsmod's own bar marked.\n`); `nametagsDump\n` / GRAY `  Dump each player's nametag diagnostics.\n` / two DARK_GRAY (`  Anni gate, registry hit, tier and role, the\n`, `  display name, and the colour it would get.\n`); `ghostsPromptDump\n` / GRAY `  Log the ghosts-prompt inputs.\n` / two DARK_GRAY (`  To the log, not chat: the gate, each player's\n`, `  ghost flag, and whether the prompt would fire.\n`); `zoneLinesDump\n` / GRAY `  Dump the zone-line renderer's inputs.\n` / two DARK_GRAY (`  Gate, toggle and cache state, then each zone\n`, `  disc and its distance from you.\n`); `rsvpDump\n` / GRAY `  Log the RSVP client's state.\n` / two DARK_GRAY (`  To the log, not chat: auth, queue depth, the\n`, `  last attempt and ack, and the rsvp block.\n`); `retroDump\n` / GRAY `  Dump retro textures' state to chat.\n` / two DARK_GRAY (`  Whether drawn, why stopped, the last build's\n`, `  counts, parts off, Wynntils settings switched.\n`); then GRAY `Requires: ` and WHITE `None (public)`. Action heads are written `/wv debug trigger <name>\n`.
- **`requiresFooter_coloursEachAccessStateOnEveryGatedPage`**: For each of `DENIED`, `GRANTED` and `CONFIRMED`, the last sibling of the check, laurels, return, staff, list and line pages has the right label and red, green or aqua colour.
  - For each `access` in `ACCESS_COLOURS` (DENIED to RED, GRANTED to GREEN, CONFIRMED to AQUA; `expected` is that colour): the last sibling of `buildHelpCheck(access)` is `Staff` in the `expected` colour.
  - For the same three `access` values: the last sibling of `buildHelpLaurels(access)` is `Staff` in the `expected` colour.
  - For the same three `access` values: the last sibling of `buildHelpReturn(access)` is `Returners guild member` in the `expected` colour.
  - For the same three `access` values: the last sibling of `buildHelpStaff(access)` is `Unlocked` in the `expected` colour.
  - For the same three `access` values: the last sibling of `buildHelpList(access)` is `Veteran (Returners, waitlist, or honourary)` in the `expected` colour.
  - For the same three `access` values: the last sibling of `buildHelpLine(access)` is `Returners guild member` in the `expected` colour.
- **`access_resolvesAllFourSignalPairs`**: `access(met, confirmed)` gives `DENIED` for (false, false), `GRANTED` for (true, false) and `CONFIRMED` for (true, true) and (false, true); a server confirmation outranks a stale local signal.
  - `HelpCommands.access(false, false)` equals `Access.DENIED`.
  - `HelpCommands.access(true, false)` equals `Access.GRANTED`.
  - `HelpCommands.access(true, true)` equals `Access.CONFIRMED`.
  - `HelpCommands.access(false, true)` equals `Access.CONFIRMED` (server-confirmed outranks a stale local signal).

### `InviteGateTest`

Test: [`InviteGateTest.java`](../src/test/java/org/wynnvets/commands/InviteGateTest.java) · Subject: [`InviteGate`](../src/client/java/org/wynnvets/commands/InviteGate.java), [`MembershipSnapshot`](../src/client/java/org/wynnvets/datamodels/MembershipSnapshot.java)

The `/gu invite` gate decides from temporary-server's `check_membership` reply. The suite pins that a non-staff member's invite verdict (no Discord blob) is usable and a `may_invite: false` verdict blocks, that a staff snapshot still needs its Discord blob and blocks on `blocklisted`, and which entry verdict (`entryVerdict`) a staff, member, pending-key, keyless, rejected-key or other-tier session gets. Snapshots are parsed from JSON with `Json.GSON`.

- **`aMembersVerdictIsUsableWithoutTheDiscordBlob`**: A verdict with no `discord` drives the gate for a non-staff player.
  - `snapshotUsable(verdict(may_invite true), false)` is true.
- **`aStaffSnapshotStillNeedsItsDiscordBlob`**: For staff, only a snapshot carrying `discord` is usable.
  - `snapshotUsable(verdict, true)` is false; `snapshotUsable({"discord":{"linked":true}}, true)` is true.
- **`noSnapshotIsNeverUsable`**: A null snapshot is unusable for either audience.
  - `snapshotUsable(null, false)` and `snapshotUsable(null, true)` are false.
- **`aFalseVerdictBlocksAndATrueOneDoesNot`**: `blocksInvite` follows `may_invite`, and the verdict's `waitlist_count` is read.
  - `blocksInvite()` is true for `may_invite: false` and false for `may_invite: true`; `getWaitlistCount()` equals 3.
- **`aStaffSnapshotBlocksOnTheBlocklist`**: On a staff snapshot `blocksInvite` follows `blocklisted`.
  - True for `{"blocklisted":true}`, false for `{"blocklisted":false}` and for `{}`.
- **`onlyAStoredUnrejectedKeyIsStillBeingChecked`**: `keyStillChecking` is true only for a stored key no ack has rejected.
  - `keyStillChecking(true, false)` is true; `keyStillChecking(true, true)` and `keyStillChecking(false, false)` are false.
- **`entryVerdict_staffAlwaysProceeds`**: Confirmed staff go on to the lookup whatever the session state.
  - `entryVerdict(true, ...)` is `PROCEED` with no session and with every other flag set.
- **`entryVerdict_authenticatedMemberProceeds`**: An authenticated session of tier `member` goes on.
  - `entryVerdict(false, true, true, false, true, false)` is `PROCEED`.
- **`entryVerdict_storedUnrejectedKeyIsStillChecking`**: A stored key not yet confirmed keeps the yellow retry line.
  - `entryVerdict(false, false, true, false, false, false)` is `STILL_CHECKING`.
- **`entryVerdict_noKeyIsUnauthenticated`**: No key at all gets the unauthenticated complaint.
  - `entryVerdict(false, false, false, false, false, false)` is `UNAUTHENTICATED`.
- **`entryVerdict_rejectedKeyIsUnauthenticated`**: A key an auth ack rejected gets it too.
  - `entryVerdict(false, false, true, true, false, false)` is `UNAUTHENTICATED`.
- **`entryVerdict_authenticatedNonMemberIsStillCheckingWhileReauthIsDue`**: An authenticated waitlist, honourary or other session waits for the member tier while a Returners re-auth is due.
  - `entryVerdict(false, true, true, false, false, true)` is `STILL_CHECKING`.
- **`entryVerdict_authenticatedNonMemberIsUnauthenticatedWithoutReauth`**: With no re-auth due, the same session gets the complaint.
  - `entryVerdict(false, true, true, false, false, false)` is `UNAUTHENTICATED`.

## `org.wynnvets.config`

### `NamedColorTest`

Test: [`NamedColorTest.java`](../src/test/java/org/wynnvets/config/NamedColorTest.java) · Subject: [`NamedColor`](../src/client/java/org/wynnvets/config/NamedColor.java)

`NamedColor` is a registry of named colours (including a custom `legacy_orange` and a `transparent` entry) used by the legacy item highlighting config, with lookups by name and an opacity-to-alpha helper. The suite pins the registry's immutability, case-insensitive and locale-independent lookup, the null-on-miss and default-on-miss contracts, and the rounding, clamping and alpha-replacing behaviour of `withAlpha`. It temporarily switches the JVM default locale to Turkish in one test and restores it afterwards.

- **`getNames_isUnmodifiable`**: Adding to the returned name set throws `UnsupportedOperationException`.
  - `NamedColor.getNames().add("puce")` throws `UnsupportedOperationException`.
- **`isValid_knownNameCaseInsensitive`**: `gold`, `GOLD` and `GoLd` are all valid.
  - `isValid("gold")` is true.
  - `isValid("GOLD")` is true.
  - `isValid("GoLd")` is true.
- **`isValid_survivesATurkishDefaultLocale`**: With the default locale set to Turkish, `WHITE` is still valid and `getRgb("WHITE")` is `0xFFFFFF`, because case folding uses the root locale.
  - With the JVM default locale set to `tr`, `isValid("WHITE")` is true.
  - With the default locale set to `tr`, `getRgb("WHITE")` equals `0xFFFFFF`.
- **`isValid_doesNotTrim`**: `" gold "` and `"gold "` are not valid; surrounding whitespace is not stripped.
  - `isValid(" gold ")` is false.
  - `isValid("gold ")` is false.
- **`isValid_nullAndUnknown`**: `null`, the empty string and `puce` are not valid.
  - `isValid(null)` is false.
  - `isValid("")` is false.
  - `isValid("puce")` is false.
- **`getRgb_returnsTheStoredRgb`**: `gold` gives `0xFFAA00` in any case, `legacy_orange` gives `0xF0501E` and `mythic` gives `0x4C004C`.
  - `getRgb("gold")` equals `0xFFAA00`.
  - `getRgb("GOLD")` equals `0xFFAA00`.
  - `getRgb("legacy_orange")` equals `0xF0501E`.
  - `getRgb("mythic")` equals `0x4C004C`.
- **`getRgb_unknownIsNullNotADefault`**: An unknown name, `null`, and a name with surrounding spaces all return `null`.
  - `getRgb("puce")` is null.
  - `getRgb(null)` is null.
  - `getRgb(" gold ")` is null.
- **`getRgb_transparentIsIndistinguishableFromBlack`**: `transparent` maps to `0x000000`, equal to `black`; transparency is handled by the caller, not by this map.
  - `getRgb("transparent")` equals `0x000000`.
  - `getRgb("black")` equals `getRgb("transparent")`.
- **`getRgbOrDefault_hitIgnoresTheDefault`**: A known name returns its own RGB and not the supplied default.
  - `getRgbOrDefault("gold", 0xDC143C)` equals `0xFFAA00`.
- **`getRgbOrDefault_missAndNullTakeTheDefault`**: An unknown name or `null` returns the supplied default.
  - `getRgbOrDefault("puce", 0xDC143C)` equals `0xDC143C`.
  - `getRgbOrDefault(null, 0xDC143C)` equals `0xDC143C`.
- **`getRgbOrDefault_returnsBlackForTransparentNotTheDefault`**: `transparent` is a hit, so the result is `0x000000` rather than the default.
  - `getRgbOrDefault("transparent", 0xFFA500)` equals `0x000000`.
- **`withAlpha_endpointsOfTheOpacityRange`**: 0% opacity gives alpha `0x00` and 100% gives `0xFF`, with the RGB bits unchanged.
  - `withAlpha(0xFFAA00, 0)` equals `0x00FFAA00`.
  - `withAlpha(0xFFAA00, 100)` equals `0xFFFFAA00`.
- **`withAlpha_roundsHalfUp`**: 50% gives alpha `0x80` (127.5 rounds up), 1% gives `0x03`, and 69% gives `0xB0`.
  - `withAlpha(0xFFAA00, 50)` equals `0x80FFAA00`.
  - `withAlpha(0xFFAA00, 1)` equals `0x03FFAA00`.
  - `withAlpha(0xFFAA00, 69)` equals `0xB0FFAA00`.
- **`withAlpha_clampsOutOfRangeOpacity`**: Opacity below 0 (including `Integer.MIN_VALUE`) clamps to alpha `0x00`, and above 100 (including `Integer.MAX_VALUE`) clamps to `0xFF`, with no overflow.
  - For each `opacity` in -20, `Integer.MIN_VALUE`: `withAlpha(0xFFAA00, opacity)` equals `0x00FFAA00`.
  - For each `opacity` in 250, `Integer.MAX_VALUE`: `withAlpha(0xFFAA00, opacity)` equals `0xFFFFAA00`.
- **`withAlpha_stripsAlphaAlreadyPresentOnTheInput`**: An input that already carries alpha has it discarded: `0xFFFFAA00` at 0% becomes `0x00FFAA00`, and `0xAB123456` at 100% becomes `0xFF123456`.
  - `withAlpha(0xFFFFAA00, 0)` equals `0x00FFAA00`.
  - `withAlpha(0xAB123456, 100)` equals `0xFF123456`.

### `ShippedConfigTest`

Test: [`ShippedConfigTest.java`](../src/test/java/org/wynnvets/config/ShippedConfigTest.java) · Subject: [`ShippedConfig`](../src/client/java/org/wynnvets/config/ShippedConfig.java), and the `config.yml` resource the build generates from [`VetsConfigDefaults`](../src/client/java/org/wynnvets/config/VetsConfigDefaults.java)

`ShippedConfig` reads the `config.yml` bundled in the mod jar, whose values are the defaults that `/wv config <key> default` restores. The suite pins the YAML parse, the typed reads that return `null` for a missing key or a wrong type, and that the real `config.yml` on the test classpath holds exactly `VetsConfigDefaults.firstRunValues()`, which fails if the build's `generateConfigYml` wiring breaks. It bypasses the Fabric-dependent `load()` by assigning the package-private `values` field directly and clears it after each test; the last test reads the real resource from disk.

- **`parse_keepsEachValuesType`**: A YAML document with a boolean, an integer, an empty quoted string and a plain string parses to a `Boolean`, a number of 69, `""` and `"orange"`.
  - `parsed.get("flag")` equals `Boolean.TRUE`, where `parsed` is `ShippedConfig.parse` of the YAML lines `flag: true`, `opacity: 69`, `empty: ''`, `name: orange`.
  - `parsed.get("opacity")`, as a Number, has `longValue()` equal to `69L`.
  - `parsed.get("empty")` equals `""`.
  - `parsed.get("name")` equals `"orange"`.
- **`parse_readsNothingFromADocumentThatIsNotAMapping`**: A YAML list and an empty document both parse to an empty map.
  - Parsing the YAML sequence `- a` / `- b` gives `Map.of()`.
  - Parsing the empty string gives `Map.of()`.
- **`typedReads_returnNullForAMissingKeyOrTheWrongType`**: `bool`, `number` and `string` return the value for the matching type and `null` for a mismatched type or missing key; a quoted `'true'` is a string, not a boolean.
  - `ShippedConfig.bool("flag")` equals `Boolean.TRUE`, where `values` is the parse of `flag: true`, `opacity: 69`, `name: orange`, `quoted: 'true'`.
  - `ShippedConfig.number("opacity")` equals `69L`.
  - `ShippedConfig.string("name")` equals `"orange"`.
  - `ShippedConfig.string("quoted")` equals `"true"`, since the quoted value is a string.
  - For each `key` in `quoted`, `name`: `ShippedConfig.bool(key)` is null.
  - `ShippedConfig.number("flag")` is null.
  - `ShippedConfig.string("opacity")` is null.
  - `ShippedConfig.bool("missing")` is null.
- **`theShippedFileHoldsTheFirstRunValues`**: The bundled `/config.yml` starts with the generated-file header and has the same key set and values as `firstRunValues()`, with integers compared numerically.
  - The resource `/config.yml` from the test classpath is not null, so the stream opens.
  - The file text (UTF-8) starts with `# Written by the build from VetsConfigDefaults`.
  - The keys of `shipped` (the parsed file) equal the keys of `expected`, where `expected` is `VetsConfigDefaults.firstRunValues()`.
  - For each entry of `expected` whose value is a `Long`: the shipped value, as a Number, has `longValue()` equal to the expected value's `longValue()`.
  - For each other entry of `expected`: `shipped.get(key)` equals the expected value.

### `VetsConfigDefaultsTest`

Test: [`VetsConfigDefaultsTest.java`](../src/test/java/org/wynnvets/config/VetsConfigDefaultsTest.java) · Subject: [`VetsConfigDefaults`](../src/client/java/org/wynnvets/config/VetsConfigDefaults.java)

`VetsConfigDefaults` holds the values `config.json` starts from; they also feed the shipped `config.yml` and `/wv config <key> default`. The suite pins every user-facing default against a frozen literal table in the test, and checks that each user key in `VetsConfigSchema.USER_CONFIG_KEYS` has a default of the right Java type, with the tri-state `handleSpoilers` left unset. Six internal defaults are pinned too: `retroTextures`, `extrasPanorama` and `extrasEmotes` start off, and `retroWynntilsSnapshot`, `retroPartsOff` and `sudokuProgress` start empty. It needs no running client because `VetsConfigDefaults` has no static state and does not load `VetsConfig`.

- **`userDefaults_areTheFirstRunValues`**: Each entry in the frozen user-default table (for example `printMOTD` true, `colorBlindMode` false, `legacyItemBackgroundGradientTopOpacity` 69) equals the value in `firstRunValues()`.
  - For each `(key, expected)` in the test's 30-entry `USER_DEFAULTS` table, from `legacyItemHighlighting` (true) to `moreReliableGuildCheck` (true): `VetsConfigDefaults.firstRunValues().get(key)` equals `expected`. Non-true entries: `colorBlindMode` false, `legacyItemBackgroundGradientTopOpacity` 69L, `legacyItemBackgroundGradientBottomOpacity` 100L, `vetsAnniRoleStyle` `"descriptive"`, `vetsAnniFlashIntensity` `"normal"`, `legacyItemBackgroundGradientTop` `"orange"`, `legacyItemBackgroundGradientBottom` `"crimson"`, `legacyItemForegroundSprite` `"box_gradient_2"`, `legacyItemForegroundColor` `"orange"`.
- **`everyUserKeyHasADefaultOfItsKind_andTheTriStateIsLeftOut`**: The pinned keys plus `handleSpoilers` equal `USER_CONFIG_KEYS`; tri-state keys have no default entry, int keys are `Long`, string keys are `String`, and the rest are `Boolean`.
  - `Set.copyOf(List.of(VetsConfigSchema.USER_CONFIG_KEYS))` equals `pinned`, the 30 `USER_DEFAULTS` keys plus `handleSpoilers`: 31 names, so `USER_CONFIG_KEYS` holds exactly those and no others.
  - For each `key` in `USER_CONFIG_KEYS` where `isTriStateKey(key)` (only `handleSpoilers`): `values` does not contain `key`, where `values` is `firstRunValues()`.
  - For each `key` where `isIntKey(key)` (the two `legacyItemBackgroundGradient*Opacity` keys): `values.get(key)` is a `Long`.
  - For each `key` where `isStringKey(key)` (the keys of `STRING_CONFIG_KEYS`): `values.get(key)` is a `String`.
  - For each other `key` in `USER_CONFIG_KEYS` (the remaining boolean keys): `values.get(key)` is a `Boolean`.
- **`retroTextures_isOffOnAFirstRun`**: Retro textures start off, so installing vetsmod does not change how Wynncraft looks until `/wv retro on`.
  - `firstRunValues().get("retroTextures")` equals `Boolean.FALSE`.
- **`retroWynntilsSnapshot_isEmptyOnAFirstRun`**: Retro starts with no Wynntils setting switched, so there is nothing to put back.
  - `firstRunValues().get("retroWynntilsSnapshot")` equals `""`.
- **`retroPartsOff_isEmptyOnAFirstRun`**: Retro starts with every part on.
  - `firstRunValues().get("retroPartsOff")` equals `""`.
- **`sudokuProgress_isEmptyOnAFirstRun`**: There is no sudoku board on a first run.
  - `firstRunValues().get("sudokuProgress")` equals `""`.
- **`extrasPanorama_isOffOnAFirstRun`**: The main menu keeps its own panorama until `/wv extras panorama on`.
  - `firstRunValues().get("extrasPanorama")` equals `false`.
- **`extrasEmotes_isOffOnAFirstRun`**: Vets chat keeps its emoji as sent until `/wv extras emotes on`, and the seed is what lets that command turn it on, since `VetsConfig.set` skips unknown keys.
  - `firstRunValues().get("extrasEmotes")` equals `false`.
- **`firstRunValues_includeTheDebugKeys`**: `firstRunValues()` contains the debug key `itemDump` with value `false`.
  - `firstRunValues().get("itemDump")` equals `Boolean.FALSE`.

### `VetsConfigKeysTest`

Test: [`VetsConfigKeysTest.java`](../src/test/java/org/wynnvets/config/VetsConfigKeysTest.java) · Subject: [`VetsConfigKeys`](../src/client/java/org/wynnvets/config/VetsConfigKeys.java)

`VetsConfigKeys` is the list of string constants naming each setting as stored in `config.json`. Those names are the file format: renaming one makes existing values unreadable and they are dropped at the next save. The suite compares the constants against a frozen constant-to-name table, read by reflection over all public static final `String` fields, so an added, removed or renamed key fails, and it checks the on-disk names are distinct. The table, `EXPECTED`, is package-private: `VetsConfigSchemaTest` takes its key names from it.

- **`everyKeyConstant_hasItsOnDiskName`**: The reflected map of constant name to string value equals the frozen expected table, in both content and key set.
  - `keyConstants()`, the sorted map of every public static final `String` field of `VetsConfigKeys` (constant name to value), equals `new TreeMap<>(EXPECTED)`: the 51 frozen pairs from `VETS_AUTOMESSAGE` to `vetsAutomessage` through `LEGACY_ITEM_FOREGROUND_COLOR` to `legacyItemForegroundColor`.
- **`onDiskNames_areDistinct`**: No two constants share the same on-disk name.
  - For each `name` in the values of `keyConstants()`: `seen.add(name)` is true, meaning no earlier constant has the same on-disk name.

### `VetsConfigSchemaTest`

Test: [`VetsConfigSchemaTest.java`](../src/test/java/org/wynnvets/config/VetsConfigSchemaTest.java) · Subject: [`VetsConfigSchema`](../src/client/java/org/wynnvets/config/VetsConfigSchema.java)

`VetsConfigSchema` holds the key tables behind `/wv config`: which keys users may set, their print order, which keys are tri-state, string or int, and the valid-value lists for fixed-choice keys. The suite pins each table against a frozen literal and checks that the `is*Key` predicates and `fixedValuesOf`/`isFixedValue` agree with those arrays across every known key name plus a debug key and an unknown name. One guard reads `STRING_CONFIG_KEYS` itself: every string key is a colour key, the sprite key, or has a fixed value list. `ALL_NAMES` is built from `VetsConfigKeysTest.EXPECTED`'s on-disk names, in its order, then `itemDump` and `noSuchKey`, so a key is checked here as soon as it is pinned there.

- **`userConfigKeys_inPrintOrder`**: `USER_CONFIG_KEYS` equals the expected array in exactly that order, which is the order `configList` prints.
  - `VetsConfigSchema.USER_CONFIG_KEYS` equals, in order, the 31 names from `legacyItemHighlighting` (first) to `moreReliableGuildCheck` (last). `legacyItemUnderrolling` is 3rd and `handleSpoilers` 30th.
- **`typeLists`**: `TRISTATE_KEYS` is `handleSpoilers`, `STRING_CONFIG_KEYS` is the four colour/sprite keys plus role style and flash intensity, and `INT_CONFIG_KEYS` is the two gradient opacity keys.
  - `TRISTATE_KEYS` equals `["handleSpoilers"]`.
  - `STRING_CONFIG_KEYS` equals, in order, `legacyItemBackgroundGradientTop`, `legacyItemBackgroundGradientBottom`, `legacyItemForegroundSprite`, `legacyItemForegroundColor`, `vetsAnniRoleStyle`, `vetsAnniFlashIntensity`.
  - `INT_CONFIG_KEYS` equals, in order, `legacyItemBackgroundGradientTopOpacity`, `legacyItemBackgroundGradientBottomOpacity`.
- **`validValueLists`**: `VALID_ROLE_STYLES`, `VALID_FLASH_INTENSITIES` and `VALID_SPRITES` equal their expected ordered arrays.
  - `VALID_ROLE_STYLES` equals, in order, `descriptive`, `short`, `formal`.
  - `VALID_FLASH_INTENSITIES` equals, in order, `subtle`, `normal`, `strong`.
  - `VALID_SPRITES` equals, in order, the 10 names from `wynn` (first) to `box_gradient_2` (last).
- **`fixedValuesOf_mapsOnlyRoleStyleAndFlashIntensity`**: For every known name, `fixedValuesOf` returns the role-style or flash-intensity list for those two keys and `null` for all others.
  - For `name` = `vetsAnniRoleStyle` in `ALL_NAMES` (`vetsAutomessage` first, `noSuchKey` last): `fixedValuesOf(name)` equals `descriptive`, `short`, `formal`.
  - For `name` = `vetsAnniFlashIntensity`: `fixedValuesOf(name)` equals `subtle`, `normal`, `strong`.
  - For every other name in `ALL_NAMES`: `fixedValuesOf(name)` is null.
- **`isFixedValue_acceptsTheListedLowercaseValuesOnly`**: Listed lowercase values pass for their key; wrong-list values, upper case `SHORT`, empty, `null`, colour keys and unknown keys fail.
  - For each `v` in `descriptive`, `short`, `formal`: `isFixedValue("vetsAnniRoleStyle", v)` is true.
  - For each `v` in `subtle`, `normal`, `strong`: `isFixedValue("vetsAnniFlashIntensity", v)` is true.
  - For each `value` in `red`, `SHORT`, `""`, null: `isFixedValue("vetsAnniRoleStyle", value)` is false.
  - `isFixedValue("vetsAnniFlashIntensity", "short")` is false.
  - `isFixedValue("legacyItemForegroundColor", "orange")` is false.
  - `isFixedValue("noSuchKey", "normal")` is false.
- **`everyStringKey_isAColourKeyTheSpriteKeyOrHasAFixedList`**: Each entry in `STRING_CONFIG_KEYS` is one of the colour or sprite keys or has a non-null fixed-value list, so a new string key without a list fails here instead of being validated as a colour name.
  - For each `key` in `STRING_CONFIG_KEYS`: `key` is one of `legacyItemBackgroundGradientTop`, `legacyItemBackgroundGradientBottom`, `legacyItemForegroundColor`, `legacyItemForegroundSprite`, or `fixedValuesOf(key)` is not null.
- **`predicates_agreeWithTheirArrays`**: For every known key name, `isUserConfigKey`, `isTriStateKey`, `isStringKey` and `isIntKey` match membership in their respective arrays.
  - For each `name` in `ALL_NAMES`: `isUserConfigKey(name)` equals whether `name` is in `USER_CONFIG_KEYS`.
  - For each `name` in `ALL_NAMES`: `isTriStateKey(name)` equals whether `name` is in `TRISTATE_KEYS`.
  - For each `name` in `ALL_NAMES`: `isStringKey(name)` equals whether `name` is in `STRING_CONFIG_KEYS`.
  - For each `name` in `ALL_NAMES`: `isIntKey(name)` equals whether `name` is in `INT_CONFIG_KEYS`.

## `org.wynnvets.datamodels`

### `UserTest`

Test: [`UserTest.java`](../src/test/java/org/wynnvets/datamodels/UserTest.java) · Subject: [`User`](../src/client/java/org/wynnvets/datamodels/User.java)

`User` is the data model for a Wynncraft `/v3/player` payload. `isInVets()` reports whether the player's guild is the Returners guild: the suite pins that only a guild object whose `uuid` equals `VetsApi.GUILD_UUID` counts, and that a missing guild, a null guild, or a guild without a uuid return `false` rather than throwing. `getFirstJoinInstant()` and `getLastJoinInstant()` read the `firstJoin` and `lastJoin` timestamps as instants, `null` when absent or unparseable, while the string getters keep cutting at the `T`. Payloads are small hand-written JSON strings parsed with the shared `Json.GSON`, as the real fetchers parse them.

- **`isInVets_returnersGuild`**: A guild object whose uuid is `VetsApi.GUILD_UUID` returns `true`.
  - `parse(json).isInVets()` is true, where `json` is `{"guild": {"uuid": VetsApi.GUILD_UUID}}` and `parse` is `Json.GSON.fromJson(json, User.class)`.
- **`isInVets_otherGuild`**: A guild object with a different uuid returns `false`.
  - `parse(json).isInVets()` is false, where `json` is `{"guild": {"uuid": "bbbbbbbb-1111-2222-3333-444444444444"}}`.
- **`isInVets_noGuild`**: An empty payload and `"guild": null` both return `false`.
  - For each `json` in `{}`, `{"guild": null}`: `parse(json).isInVets()` is false.
- **`isInVets_guildWithoutUuid`**: A guild with only a name, and a guild with `"uuid": null`, return `false` rather than throwing.
  - For each `json` in `{"guild": {"name": "Returners"}}`, `{"guild": {"uuid": null}}`: `parse(json).isInVets()` is false.
- **`joinInstants_parseTheApiTimestamps`**: A payload with millisecond `Z` timestamps gives both instants, and the string date getters still return the part before the `T`.
  - `getFirstJoinInstant()` equals `Instant.parse("2015-10-14T01:00:00Z")` and `getLastJoinInstant()` equals `Instant.parse("2026-10-22T01:07:00Z")`, for `firstJoin` `2015-10-14T01:00:00.000Z` and `lastJoin` `2026-10-22T01:07:00.000Z`.
  - `getFirstJoinDate()` equals `"2015-10-14"` and `getLastJoinDate()` equals `"2026-10-22"`.
- **`joinInstants_keepAnOffsetAsTheSameMoment`**: A timestamp with a UTC-3 offset parses to the same moment as its UTC form.
  - `getLastJoinInstant()` equals `Instant.parse("2026-10-22T01:07:00Z")`, for `lastJoin` `2026-10-21T22:07:00-03:00`.
- **`joinInstants_nullWhenAbsentOrUnparseable`**: Absent fields, and text that is not an instant, give `null`; the date getter still returns text without a `T` as it is.
  - For `{}`: `getFirstJoinInstant()` and `getLastJoinInstant()` are null.
  - For `firstJoin` `not a time` and `lastJoin` `2026-10-22`: both instant getters are null, and `getLastJoinDate()` equals `"2026-10-22"`.

## `org.wynnvets.distribute`

### `DistributeRunsTest`

Test: [`DistributeRunsTest.java`](../src/test/java/org/wynnvets/distribute/DistributeRunsTest.java) · Subject: [`DistributeRuns`](../src/client/java/org/wynnvets/distribute/DistributeRuns.java)

`DistributeRuns` names a run in its chat lines by the noun it was submitted with. The suite pins the three line builders: `/wv distribute` submits `"distribution"` and its queued, stop and cancelled lines are asserted byte for byte, then the same lines for a `"laurels update"` run and a queue of mixed runs. Only the package-private builders are exercised; the run state is static, and a queued run starts through the tick scheduler, which a test cannot boot.

- **`aRunQueuedBehindADistributionSaysItStartsWhenThatDistributionFinishes`**: The queued line names the current run, here a distribution.
  - `queuedLine("distribution")` equals `Queued: starts when the current distribution finishes.`
- **`aRunQueuedBehindALaurelsUpdateNamesTheUpdate`**: The queued line follows the current run's noun.
  - `queuedLine("laurels update")` equals `Queued: starts when the current laurels update finishes.`
- **`aStoppedDistributionStillSaysDistributionStopped`**: A distribution's stop line names it a distribution.
  - `stopLine("distribution", "the Members menu is not open")` equals `Distribution stopped: the Members menu is not open.`
- **`aStoppedLaurelsUpdateIsCapitalisedAndNamed`**: The noun is capitalised at the start of the stop line.
  - `stopLine("laurels update", "the streak walk timed out")` equals `Laurels update stopped: the streak walk timed out.`
- **`cancelledDistributionsAreCountedAndPluralised`**: A distribution's cancelled line counts the runs: singular for one, plural for more.
  - `cancelledLine(["distribution"])` equals `Cancelled 1 queued distribution.`
  - `cancelledLine(["distribution", "distribution"])` equals `Cancelled 2 queued distributions.`
- **`cancelledRunsOfOneKindAreNamedByIt`**: Queued runs that share a noun are named by it, pluralised.
  - `cancelledLine(["laurels update", "laurels update", "laurels update"])` equals `Cancelled 3 queued laurels updates.`
- **`cancelledRunsOfMixedKindsAreJustRuns`**: Queued runs of different nouns are called runs.
  - `cancelledLine(["distribution", "laurels update"])` equals `Cancelled 2 queued runs.`
  - `cancelledLine(["laurels update", "distribution", "laurels update"])` equals `Cancelled 3 queued runs.`

### `MembersGuiTest`

Test: [`MembersGuiTest.java`](../src/test/java/org/wynnvets/distribute/MembersGuiTest.java) · Subject: [`MembersGui`](../src/client/java/org/wynnvets/distribute/MembersGui.java)

`MembersGui` describes the layout of Wynncraft's `<guild>: Members` menu: its title pattern, its two page-button slots and patterns, and which slots hold player-head tiles. The suite pins `isTileSlot` with a boundary sweep around the rows 0-4 by columns 2-8 tile area, including the two page-button slots, which sit one column outside it. The literals that mirror Wynntils' `GuildMemberListContainer` (the title and page-button patterns and slot numbers) are not pinned, since with Wynntils absent at test runtime nothing can compare them with the originals. The suite also pins `pageTurned`, the check the walker waits on after a Next or Previous click: true only when the new scan is non-empty and no tile slot still holds the name it held on the old page, so a name recurring in another slot still counts as turned (checked with Metrafish, Holidaze, Wenweia and Nazzae in slots 2 and 3). The tests call static members directly, with a small `assertTile` / `assertNotTile` helper that reports row and column in the failure message.

Asserting helpers:

- **`assertNotTile`**: `MembersGui.isTileSlot(slot)` is false for the given `slot`; the failure message names the slot's row and column.
- **`assertTile`**: `MembersGui.isTileSlot(slot)` is true for the given `slot`; the failure message names the slot's row and column.

Tests:

- **`slotsLeftOfTheTileAreaAreNotTiles`**: Slots 0 and 1 (row 0, columns 0 and 1) are not tiles.
  - `MembersGui.isTileSlot(0)` is false (slot 0, row 0, column 0).
  - `MembersGui.isTileSlot(1)` is false (slot 1, row 0, column 1, one column short of the first tile).
- **`theFirstTileOfTheTopRowIsATile`**: Slot 2 (row 0, column 2), the first tile, is a tile.
  - `MembersGui.isTileSlot(2)` is true (row 0, column 2, the first tile).
- **`theLastColumnOfTheTopRowIsATile`**: Slot 8 (row 0, column 8) is a tile.
  - `MembersGui.isTileSlot(8)` is true (row 0, column 8).
- **`theLastTileOfTheBottomRowIsATile`**: Slot 44 (row 4, column 8), the last tile, is a tile.
  - `MembersGui.isTileSlot(44)` is true (row 4, column 8, the last tile).
- **`slotsBelowTheTileAreaAreNotTiles`**: Slots 47 and 53 (row 5, columns 2 and 8, directly below the first and last tiles of the bottom row) are not tiles. Both sit inside the tile columns, so only the row bound keeps them out.
  - `MembersGui.isTileSlot(47)` is false (row 5, column 2).
  - `MembersGui.isTileSlot(53)` is false (row 5, column 8).
- **`thePreviousPageButtonIsNotATile`**: `PREVIOUS_PAGE_SLOT` (10, row 1 column 1) is not a tile, so the walker never collects a page button as a member.
  - `MembersGui.isTileSlot(MembersGui.PREVIOUS_PAGE_SLOT)` is false; `PREVIOUS_PAGE_SLOT` is 10 (row 1, column 1).
- **`theNextPageButtonIsNotATile`**: `NEXT_PAGE_SLOT` (28, row 3 column 1) is not a tile.
  - `MembersGui.isTileSlot(MembersGui.NEXT_PAGE_SLOT)` is false; `NEXT_PAGE_SLOT` is 28 (row 3, column 1).
- **`aNegativeSlotIsNotATileAndDoesNotThrow`**: Slot -1 returns false without throwing: truncating `/` and `%` put it in column -1, and `MembersListSearcher.onSetSlot` passes on whatever slot an event carries.
  - `MembersGui.isTileSlot(-1)` is false (row 0, column -1); the call does not throw.
- **`pageTurned_falseWhileTheOldPageIsStillShowing`**: When the new scan is the old page itself (Metrafish in slot 2, Holidaze in slot 3), `pageTurned` is false.
  - `MembersGui.pageTurned(OLD_PAGE, OLD_PAGE)` is false, where `OLD_PAGE` is `Map.of(2, "Metrafish", 3, "Holidaze")`.
- **`pageTurned_trueOnceEveryTileIsNew`**: When both slots hold new names (Wenweia, Nazzae), `pageTurned` is true.
  - `MembersGui.pageTurned(OLD_PAGE, Map.of(2, "Wenweia", 3, "Nazzae"))` is true.
- **`pageTurned_falseOnAPartlyUpdatedPage`**: When slot 3 still holds Holidaze, `pageTurned` is false because the page has not finished turning.
  - `MembersGui.pageTurned(OLD_PAGE, Map.of(2, "Wenweia", 3, "Holidaze"))` is false.
- **`pageTurned_trueWhenATileNameRecursInAnotherSlot`**: When the old page's Metrafish reappears in a different slot (another member with the same tile name), `pageTurned` is still true.
  - `MembersGui.pageTurned(OLD_PAGE, Map.of(2, "Wenweia", 3, "Metrafish"))` is true.
- **`pageTurned_falseOnAnEmptyPage`**: An empty new scan is false, since an empty scan proves nothing while the tiles may be mid-update.
  - `MembersGui.pageTurned(OLD_PAGE, Map.of())` is false.

## `org.wynnvets.distribute.command`

### `NameOrSelectorArgumentTest`

Test: [`NameOrSelectorArgumentTest.java`](../src/test/java/org/wynnvets/distribute/command/NameOrSelectorArgumentTest.java) · Subject: [`NameOrSelectorArgument`](../src/client/java/org/wynnvets/distribute/command/NameOrSelectorArgument.java)

`NameOrSelectorArgument` is the Brigadier argument type for the `<name>` slot of `/wv distribute`; it reads one token so `@random` and plain usernames both parse. The suite pins its lexical rule: any non-empty run of non-space characters, with no selector whitelist and no quote handling, non-greedy so later arguments still parse. It drives the type through a real Brigadier `StringReader`, so no Minecraft client is needed.

- **`parse_plainUsername`**: `PlayerName` parses to itself.
  - `parse("PlayerName")` equals `"PlayerName"`. `parse(s)` is the local helper that returns `TYPE.parse(new StringReader(s))`, where `TYPE` is `NameOrSelectorArgument.nameOrSelector()`.
- **`parse_atSelector`**: `@random` parses to itself, which `StringArgumentType.string()` would reject.
  - `parse("@random")` equals `"@random"`.
- **`parse_anyAtTokenNotJustTheKnownSelectors`**: `@a`, `@anything` and `@@` all parse unchanged, since there is no selector whitelist.
  - For each input `"@a"`, `"@anything"`, `"@@"`: `parse(input)` equals `input`.
- **`parse_quoteIsAnOrdinaryCharacter`**: An unbalanced `"quoted` and a balanced `"a"` are returned with the quotes intact and no error.
  - `parse("\"quoted")` equals `"quoted` (leading double quote, unbalanced, kept as data).
  - `parse("\"a\"")` equals `"a"` (both quotes kept).
- **`parse_onlyTheLiteralSpaceTerminatesTheToken`**: A tab or newline between letters (a, tab, b and a, newline, b) does not end the token; each parses whole.
  - `parse("a` U+0009 `b")` equals `a` U+0009 `b` (the tab is kept inside the token).
  - `parse("a` U+000A `b")` equals `a` U+000A `b` (the newline is kept inside the token).
- **`parse_stopsAtTheFirstSpaceAndLeavesItUnconsumed`**: Parsing `@random emeralds 64` returns `@random`, leaves the cursor at 7 on the space, so Brigadier can consume the separator.
  - `TYPE.parse(reader)`, where `reader` is a `StringReader` over `@random emeralds 64`, equals `"@random"`.
  - `reader.getCursor()` equals `7` (the position of the space after `@random`).
  - `reader.peek()` equals `' '` (the space U+0020 is still unconsumed).
- **`parse_resumesOnTheNextTokenAfterTheSeparator`**: After `Metrafish` is read and the reader skips the space, a second parse returns `Holidaze`.
  - `TYPE.parse(reader)`, where `reader` is a `StringReader` over `Metrafish Holidaze`, equals `"Metrafish"`.
  - After `reader.skip()` consumes the one-character separator, `TYPE.parse(reader)` equals `"Holidaze"`.
- **`parse_emptyInputThrows`**: Empty input throws `CommandSyntaxException` with the raw message "Expected a member name or @selector".
  - `parse("")` throws `CommandSyntaxException`, and the exception is captured as `e`.
  - `e.getRawMessage().getString()` (the raw message text of `e`) equals `EMPTY_MESSAGE`, which is the constant `"Expected a member name or @selector"`.
- **`parse_leadingSpaceThrowsBecauseZeroCharactersWereRead`**: Input `" x"` throws the same exception, because the guard is "no characters read" rather than "input is empty".
  - `parse(" x")` (leading space) throws `CommandSyntaxException`, and the exception is captured as `e`.
  - `e.getRawMessage().getString()` equals `EMPTY_MESSAGE`.
- **`getExamples_areTheTwoDocumentedForms`**: `getExamples()` is `PlayerName` then `@random`.
  - `List.copyOf(TYPE.getExamples())` equals `List.of("PlayerName", "@random")`, in that order.

## `org.wynnvets.distribute.distributor`

### `GraidsDistributorTest`

Test: [`GraidsDistributorTest.java`](../src/test/java/org/wynnvets/distribute/distributor/GraidsDistributorTest.java) · Subject: [`GraidsDistributor`](../src/client/java/org/wynnvets/distribute/distributor/GraidsDistributor.java)

`GraidsDistributor` implements `@graids` distribution: it counts each member's guild-raid participation and splits the reward count in proportion, with the remainder handed out as random +1 bonuses. The suite pins `buildDistribution` (floor shares, queue order by frequency descending then name case-insensitively, total conserved, zero-share entries dropped, degenerate inputs yielding an empty queue) and `filterIndex` (the NoAspects opt-out applied to the name index by value). Both are package-private seams; `countGraidFrequencies` and `joinLore` are left out because they need Wynntils types. Helper methods extract names, counts and sums from the returned `Deque<DistributionQueue.Distribution>`, and the random bonus is handled by asserting invariants rather than exact counts where it matters.

- **`queueIsOrderedByFrequencyDescending`**: Frequencies low=1, high=3, mid=2 over 12 rewards queue the names as high, mid, low.
  - `names(queue)` (the `legacyName()` of each queued `Distribution` in iteration order) equals `["high", "mid", "low"]`, where `queue` is `GraidsDistributor.buildDistribution` over `low`=1, `high`=3, `mid`=2 with 12 rewards.
- **`equalFrequenciesTieBreakOnNameCaseInsensitively`**: `Metrafish` and `holidaze` tied at 2 queue as `holidaze`, `Metrafish`, so the tie-break ignores case (a plain ASCII compare would put `Metrafish` first).
  - `names(queue)` equals `["holidaze", "Metrafish"]`, where `queue` is `buildDistribution` over `Metrafish`=2, `holidaze`=2 with 4 rewards.
- **`sharesAreProportionalToParticipation`**: A 3:1 participation split of 8 rewards gives counts 6 and 2, not 4 and 4.
  - `names(queue)` equals `["a", "b"]`, where `queue` is `buildDistribution` over `a`=3, `b`=1 with 8 rewards.
  - `counts(queue)` (the `count()` of each queued `Distribution`, in order) equals `[6, 2]`.
- **`anExactDivisionLeavesNoRemainderAndIsFullyDeterministic`**: A 2:1 split of 6 gives exactly 4 and 2 in order a, b.
  - `names(queue)` equals `["a", "b"]`, where `queue` is `buildDistribution` over `a`=2, `b`=1 with 6 rewards.
  - `counts(queue)` equals `[4, 2]`.
- **`theRemainderIsHandedOutAsAPlusOneAndTheOrderStillHolds`**: Three equal participants over 4 rewards queue alphabetically, total 4, with sorted counts 1, 1, 2.
  - `names(queue)` equals `["a", "b", "c"]`, where `queue` is `buildDistribution` over `c`=1, `a`=1, `b`=1 with 4 rewards.
  - `sum(queue)` (the total of the queued counts) equals `4`.
  - `sorted` (a sorted copy of `counts(queue)`) equals `[1, 1, 2]`.
- **`everyParticipantDrawsAtMostOneBonus`**: Over 50 trials, three equal participants and 5 rewards never give anyone more than 2, and the total stays 5.
  - For each of 50 trials, for each `count` in `counts(queue)`, where `queue` is `buildDistribution` over `a`=1, `b`=1, `c`=1 with 5 rewards: `count` is at most `2`.
  - For each of the 50 trials: `sum(queue)` equals `5`.
- **`theTotalIsConservedAcrossAWideRange`**: For counts 1 to 120 across four participants with frequencies 5, 3, 2, 1, the queue total equals the count.
  - For each `count` 1 to 120: `sum(GraidsDistributor.buildDistribution(participants, count))` equals `count`, where `participants` is `a`=5, `b`=3, `c`=2, `d`=1.
- **`participantsWhoFloorToZeroAndMissTheBonusAreNotQueued`**: One reward across frequencies 10 and 1 queues a single entry totalling 1, either `a` or `b` depending on the random bonus.
  - `queue.size()` equals `1`, where `queue` is `buildDistribution` over `a`=10, `b`=1 with 1 reward.
  - `sum(queue)` equals `1`.
  - `names(queue)` is `["a"]` or `["b"]`, since the one reward goes to a random participant.
- **`aParticipantWithAZeroShareDisappearsWhileTheRestKeepTheirOrder`**: Three rewards across frequencies 11 and 1 floor to 2 and 0, and the leftover goes to a random one of the two: either `b` draws it and follows `a`, or `a` draws it and `b`, left with nothing, is not queued. Repeated over 50 trials so that `a`'s draw, the one that shows the zero share dropped, comes up.
  - For each of 50 trials: `queue` (a list copy of `buildDistribution` over `a`=11, `b`=1 with 3 rewards) equals `[Distribution("a", 3)]` or `[Distribution("a", 2), Distribution("b", 1)]`.
- **`anEmptyFrequencyMapYieldsAnEmptyQueue`**: An empty frequency map yields an empty queue; this is guarded here, unlike `ObjectivesDistributor`.
  - `GraidsDistributor.buildDistribution(freq(), 5)` is empty, where `freq()` is an empty map.
- **`allZeroFrequenciesYieldAnEmptyQueue`**: Frequencies all 0 with 5 rewards yield an empty queue.
  - `GraidsDistributor.buildDistribution(freq("a", 0, "b", 0), 5)` is empty.
- **`zeroRewardsYieldAnEmptyQueue`**: A count of 0 yields an empty queue, since every share floors to 0 with no remainder.
  - `GraidsDistributor.buildDistribution(freq("a", 3, "b", 1), 0)` is empty.
- **`filterIndex_anEmptyExcludeSetKeepsEveryEntry`**: With an empty exclude set, `filterIndex` keeps every entry.
  - `GraidsDistributor.filterIndex(idx, Set.of())` equals `idx`, where `idx` is `{"oldname": "OldName", "newname": "OldName"}`.
- **`filterIndex_excludingAMemberDropsBothOfTheirLookupKeys`**: Excluding canonical name `OldName` removes both its current and legacy lookup keys and leaves the other member's entry.
  - `GraidsDistributor.filterIndex(idx, Set.of("OldName"))` equals `{"other": "Other"}`, where `idx` is `{"oldname": "OldName", "newname": "OldName", "other": "Other"}`.
- **`filterIndex_theExcludeSetIsMatchedAgainstTheValueNotTheKey`**: Excluding the lookup key `oldname` filters nothing, because matching is against map values.
  - `GraidsDistributor.filterIndex(idx, Set.of("oldname"))` equals `idx`, where `idx` is `{"oldname": "OldName", "newname": "OldName"}`; excluding the key `oldname` removes nothing.
- **`filterIndex_excludingEveryMemberYieldsAnEmptyMap`**: Excluding both canonical names leaves an empty map.
  - `GraidsDistributor.filterIndex(index("a", "A", "b", "B"), Set.of("A", "B"))` is empty.
- **`filterIndex_anEmptyIndexYieldsAnEmptyMap`**: An empty index with a non-empty exclude set yields an empty map.
  - `GraidsDistributor.filterIndex(index(), Set.of("A"))` is empty, where `index()` is an empty map.

### `MemberSlotPresserTest`

Test: [`MemberSlotPresserTest.java`](../src/test/java/org/wynnvets/distribute/distributor/MemberSlotPresserTest.java) · Subject: [`MemberSlotPresser`](../src/client/java/org/wynnvets/distribute/distributor/MemberSlotPresser.java)

`MemberSlotPresser` drives the "press N to send X" interaction in the Members GUI, and its nested `Resource` enum names what can be sent (aspects, tomes, emeralds). The suite pins which resource the NoAspects opt-out list gates: aspects only, so tomes and emeralds are never withheld from opted-out members. It also fixes the number of enum values so a new resource must be given an answer here. The test touches only the nested enum, which loads without running the outer class's initializer.

- **`gatedByNoAspects_isTrueForAspectsOnly`**: `Resource` has exactly three values; `ASPECTS.gatedByNoAspects()` is true, `TOMES` and `EMERALDS` are false.
  - `MemberSlotPresser.Resource.values().length` equals `3`.
  - `MemberSlotPresser.Resource.ASPECTS.gatedByNoAspects()` is true.
  - `MemberSlotPresser.Resource.TOMES.gatedByNoAspects()` is false.
  - `MemberSlotPresser.Resource.EMERALDS.gatedByNoAspects()` is false.

### `ObjectivesDistributorTest`

Test: [`ObjectivesDistributorTest.java`](../src/test/java/org/wynnvets/distribute/distributor/ObjectivesDistributorTest.java) · Subject: [`ObjectivesDistributor`](../src/client/java/org/wynnvets/distribute/distributor/ObjectivesDistributor.java)

`ObjectivesDistributor` implements `@objectives` distribution: it reads each member tile's lore to decide who completed the guild objective, then splits the reward count evenly among the completers. The suite pins `hasCompletedObjective` (header-anchored, exact-match header, first non-blank line after it decides, `current >= total`) and `buildDistribution` (even split, random +1 remainder, zero-share recipients dropped, total conserved). Both are package-private seams taking plain strings or lists. Because `buildDistribution` shuffles, its assertions sort counts and names before comparing.

- **`header_isMatchedWithEqualsSoAnyDecorationDefeatsIt`**: The exact `Guild Objective:` header works; a trailing space, a `§7` prefix, or a missing colon each make the result false.
  - `ObjectivesDistributor.hasCompletedObjective(["Guild Objective:", "- Gather Ores: 200/200"])` is true, where `HEADER` is `"Guild Objective:"`.
  - `hasCompletedObjective(["Guild Objective: ", "- Gather Ores: 200/200"])` (header with a trailing space) is false.
  - `hasCompletedObjective(["§7Guild Objective:", "- Gather Ores: 200/200"])` (header with a `§7` colour-code prefix) is false.
  - `hasCompletedObjective(["Guild Objective", "- Gather Ores: 200/200"])` (header without the colon) is false.
- **`missingHeaderIsNotCompleted`**: An empty lore list, or a progress line with no header, is not completed.
  - `hasCompletedObjective([])` is false.
  - `hasCompletedObjective(["Rank: Recruit", "- Gather Ores: 200/200"])` is false; with no header line, the progress line is not read.
- **`headerWithNothingAfterItIsNotCompleted`**: A header alone, or a header followed only by blank lines, is not completed.
  - `hasCompletedObjective([HEADER])` is false.
  - `hasCompletedObjective([HEADER, "", " "])` is false; only empty and whitespace-only lines follow.
- **`blankSeparatorLinesAfterTheHeaderAreSkipped`**: Blank and whitespace-only lines between the header and `- Gather Ores: 200/200` do not stop the scan.
  - `hasCompletedObjective([HEADER, "", "   ", "- Gather Ores: 200/200"])` is true; empty and whitespace-only lines are skipped.
- **`aNonBlankNonMatchingLineAfterTheHeaderBailsImmediately`**: A non-matching line such as `- Streak: 76` after the header returns false even if a completed progress line follows.
  - `hasCompletedObjective([HEADER, "- Streak: 76", "- Gather Ores: 200/200"])` is false; the scan stops at `- Streak: 76` and never reads the next line.
  - `hasCompletedObjective([HEADER, "Objective complete!", "- Gather Ores: 200/200"])` is false.
- **`theStreakLineAloneIsNotProgress`**: A header followed only by `- Streak: 76` is not completed, since the line has no slash and fails the progress pattern.
  - `hasCompletedObjective([HEADER, "- Streak: 76"])` is false.
- **`completionIsGreaterOrEqualNotEqual`**: `200/200` and `240/200` are complete; `199/200` is not.
  - `hasCompletedObjective([HEADER, "- Ores: 200/200"])` is true.
  - `hasCompletedObjective([HEADER, "- Ores: 240/200"])` is true; overshooting still counts.
  - `hasCompletedObjective([HEADER, "- Ores: 199/200"])` is false.
- **`aZeroOfZeroObjectiveReadsAsComplete`**: `0/0` reads as complete, a consequence of the `>=` comparison.
  - `hasCompletedObjective([HEADER, "- Ores: 0/0"])` is true.
- **`anUnparseableNumberIsSwallowedRatherThanPropagated`**: `99999999999/1` overflows `parseInt` and yields false instead of throwing.
  - `hasCompletedObjective([HEADER, "- Ores: 99999999999/1"])` is false; the numerator overflows `int`, and the call returns without throwing.
- **`theFirstMatchingLineDecidesEvenIfALaterOneWouldDisagree`**: With `1/200` followed by `200/200`, the first progress line decides and the result is false.
  - `hasCompletedObjective([HEADER, "- Ores: 1/200", "- Logs: 200/200"])` is false; the first progress line decides.
- **`buildDistribution_evenSplitGivesEveryoneTheSameCount`**: Three completers and 6 rewards queue three entries, each count 2, each name once.
  - `queue.size()` equals `3`, where `queue` is `ObjectivesDistributor.buildDistribution(["a", "b", "c"], 6)`.
  - `sortedCounts(queue)` equals `[2, 2, 2]`, where `sortedCounts` is the sorted list of each queued `Distribution.count()`.
  - `names(queue)` (the sorted list of each queued `legacyName()`) equals `["a", "b", "c"]`.
- **`buildDistribution_remainderBecomesAPlusOneBonus`**: Three completers and 7 rewards give sorted counts 2, 2, 3, with all three names queued.
  - `queue.size()` equals `3`, where `queue` is `buildDistribution(["a", "b", "c"], 7)`.
  - `sortedCounts(queue)` equals `[2, 2, 3]`.
  - `names(queue)` equals `["a", "b", "c"]`.
- **`buildDistribution_recipientsWhoWouldGetZeroAreDropped`**: Five completers and 2 rewards queue only two entries, each with count 1.
  - `queue.size()` equals `2`, where `queue` is `buildDistribution(["a", "b", "c", "d", "e"], 2)`.
  - `sortedCounts(queue)` equals `[1, 1]`.
- **`buildDistribution_totalIsAlwaysConserved`**: For seven completers and totals 0 to 64, the queued counts always sum to the total.
  - For each `total` 0 to 64, with `completers` = `["a", "b", "c", "d", "e", "f", "g"]`: the sum of the counts in `buildDistribution(completers, total)` (named `sum`) equals `total`.
- **`buildDistribution_countsNeverDifferByMoreThanOneAmongQueuedRecipients`**: For seven completers and totals 1 to 64, the largest and smallest queued counts differ by at most 1.
  - For each `total` 1 to 64, with `completers` as above: `counts` (the sorted counts of `buildDistribution(completers, total)`) has last element minus first element `<= 1`.
- **`buildDistribution_zeroTotalYieldsAnEmptyQueue`**: A total of 0 yields an empty queue.
  - `ObjectivesDistributor.buildDistribution(["a", "b"], 0)` is empty.

### `RandomDistributorTest`

Test: [`RandomDistributorTest.java`](../src/test/java/org/wynnvets/distribute/distributor/RandomDistributorTest.java) · Subject: [`RandomDistributor`](../src/client/java/org/wynnvets/distribute/distributor/RandomDistributor.java)

`RandomDistributor` implements `@random` distribution, picking recipients from the wapi roster of legacy names. The suite covers its two pure helpers. `filterNames` applies the NoAspects opt-out to that roster before any picking; it is pinned for an empty exclude set keeping every name, order preservation, case-sensitive matching and the empty-result edges, using a fixed roster of Metrafish, Holidaze and Wenweia. `distinctIgnoringCase` keeps each tile name once, first spelling wins, and must fold case independently of the JVM default locale (checked under Turkish). Both are package-private seams.

- **`anEmptyExcludeSetKeepsEveryName`**: With an empty exclude set, `filterNames` keeps the whole roster.
  - `RandomDistributor.filterNames(ROSTER, Set.of())` equals `ROSTER`, the fixture `["Metrafish", "Holidaze", "Wenweia"]`.
- **`anExcludedNameIsDroppedAndTheRestKeepTheirOrder`**: Excluding `Holidaze` leaves Metrafish, Wenweia in order.
  - `RandomDistributor.filterNames(ROSTER, Set.of("Holidaze"))` equals `["Metrafish", "Wenweia"]`.
- **`everyExcludedNameIsDropped`**: Excluding `Metrafish` and `Holidaze` leaves only Wenweia.
  - `RandomDistributor.filterNames(ROSTER, Set.of("Metrafish", "Holidaze"))` equals `["Wenweia"]`.
- **`matchingIsCaseSensitive`**: Excluding lowercase `holidaze` removes nothing, since matching is a plain `Set.contains`.
  - `RandomDistributor.filterNames(ROSTER, Set.of("holidaze"))` equals `["Metrafish", "Holidaze", "Wenweia"]`, so the lowercase `holidaze` removes nothing.
- **`excludingTheWholeRosterYieldsAnEmptyList`**: Excluding all three names yields an empty list.
  - `RandomDistributor.filterNames(ROSTER, Set.of("Metrafish", "Holidaze", "Wenweia"))` is empty.
- **`anEmptyRosterYieldsAnEmptyList`**: An empty roster with a non-empty exclude set yields an empty list.
  - `RandomDistributor.filterNames(List.of(), Set.of("Metrafish"))` is empty.
- **`distinctIgnoringCase_keepsTheFirstSpellingOfEachTileName`**: `distinctIgnoringCase` over Nazzae, Metrafish, nazzae, Holidaze, NAZZAE returns Nazzae, Metrafish, Holidaze: the first spelling of each name is kept and case-variant repeats are dropped.
  - `RandomDistributor.distinctIgnoringCase(List.of("Nazzae", "Metrafish", "nazzae", "Holidaze", "NAZZAE"))` equals `["Nazzae", "Metrafish", "Holidaze"]`: the first spelling of each name is kept, so `"nazzae"` and `"NAZZAE"` are dropped.
- **`distinctIgnoringCase_foldsAnIUnderATurkishDefaultLocale`**: With the JVM default locale set to Turkish (and restored afterwards), `METRAFISH` and `metrafish` still count as one name, so only `METRAFISH` is returned; a default-locale fold would turn the capital `I` into a dotless i and keep both.
  - With the default locale set to Turkish, `RandomDistributor.distinctIgnoringCase(List.of("METRAFISH", "metrafish"))` equals `["METRAFISH"]`: the capital `I` folds to an ASCII `i`, not a dotless one, so the two spellings are one name.

### `SplitDistributorTest`

Test: [`SplitDistributorTest.java`](../src/test/java/org/wynnvets/distribute/distributor/SplitDistributorTest.java) · Subject: [`SplitDistributor`](../src/client/java/org/wynnvets/distribute/distributor/SplitDistributor.java)

`SplitDistributor` runs the three distribution phases (`@graids`, `@objectives`, `@random`) back to back, and `splitCount` divides the total across those three pools. The suite pins that `splitCount` conserves the total, keeps the pools within one of each other, and hands the remainder to random distinct pools. It asserts exact arrays only where the shuffle does not run, and sweeps counts 0 to 255 (the Brigadier-reachable range). `splitCount` is a package-private seam.

- **`totalIsConservedAcrossTheWholeReachableRange`**: For every count from 0 to 255, the three pools sum to the count.
  - For each `count` 0 to 255: `sum(SplitDistributor.splitCount(count))` equals `count`, where `sum(pools)` is `pools[0] + pools[1] + pools[2]`.
- **`poolsNeverDifferByMoreThanOne`**: For every count from 0 to 255, the largest and smallest pool differ by at most 1.
  - For each `count` 0 to 255: `pools` (a sorted copy of `splitCount(count)`) has `pools[2] - pools[0] <= 1`.
- **`aMultipleOfThreeSplitsEvenlyAndDeterministically`**: Counts 0, 3 and 63 give exactly `{0,0,0}`, `{1,1,1}` and `{21,21,21}`.
  - For each `count` and expected array: `SplitDistributor.splitCount(count)` equals the array, in order: `0` gives `[0, 0, 0]`; `3` gives `[1, 1, 1]`; `63` gives `[21, 21, 21]`.
- **`oneLeftoverGoesToExactlyOneRandomPool`**: Count 7 gives sorted pools 2, 2, 3.
  - `sorted(SplitDistributor.splitCount(7))` equals `[2, 2, 3]`, where `sorted(pools)` is a sorted copy of `pools`.
- **`twoLeftoversGoToTwoDistinctPools`**: Count 8 gives sorted pools 2, 3, 3, so one pool cannot take both bonuses.
  - `sorted(SplitDistributor.splitCount(8))` equals `[2, 3, 3]`.
- **`countsBelowThreeGiveOneEachToThatManyPools`**: Count 1 gives sorted 0, 0, 1 and count 2 gives sorted 0, 1, 1.
  - For each `count` and expected array: `sorted(SplitDistributor.splitCount(count))` equals the array; `1` gives `[0, 0, 1]`; `2` gives `[0, 1, 1]`.
- **`theBonusReachesEveryPoolAcrossRepeatedDraws`**: Over 200 draws of count 1, each of the three pool indices receives the bonus at least once, ruling out a fixed-index remainder.
  - `seen[0] && seen[1] && seen[2]` is true, where `seen` (a `boolean[3]`) is set at index `i` whenever `pools[i]` equals `1` in any of 200 calls to `SplitDistributor.splitCount(1)`.

## `org.wynnvets.distribute.recipients`

### `NameResolverTest`

Test: [`NameResolverTest.java`](../src/test/java/org/wynnvets/distribute/recipients/NameResolverTest.java) · Subject: [`NameResolver`](../src/client/java/org/wynnvets/distribute/recipients/NameResolver.java)

`NameResolver` turns a wapi v3 guild payload into the names the Members GUI shows on its tiles (the legacy name where a member renamed, otherwise the current name). The suite pins its four string-in extractors: `extractAllLegacyNames`, `extractUuidToLegacyName`, `extractNameIndex` and `findLegacyName`. It fixes their deliberate asymmetries over malformed or uuid-less members, and that every parse failure is fail-open. Most tests share one hand-written `ROSTER` JSON fixture covering a renamed member, a name collision, a uuid-less member and a non-object entry; the Turkish-fold and walk-order tests build their own payloads, and the fail-open and `total`-bucket tests feed malformed, null or one-bucket bodies. An `@AfterEach` restores the default `Locale`, which one test sets to Turkish.

- **`extractAllLegacyNames_prefersLegacyAndFallsBackToCurrent`**: The roster yields Holidaze, Holidaze, Metrafish, OldNazzae, Broken, using the legacy name where present and the current name otherwise. The list shows two asymmetries: the malformed `Broken` entry still contributes its name, unlike in `extractUuidToLegacyName`, and `Holidaze` appears twice, because two distinct members display that name and the list is not deduplicated.
  - `names` (`NameResolver.extractAllLegacyNames(ROSTER)`, where `ROSTER` is the wapi v3 guild payload fixture) equals `["Holidaze", "Holidaze", "Metrafish", "OldNazzae", "Broken"]`, in payload order: Wenweia's legacy name, Holidaze (no legacy name, so the key), Metrafish (key), Nazzae's legacy name, Broken (key).
- **`extractUuidToLegacyName_keysOnTheNormalisedUuid`**: Keys are lowercased, undashed UUIDs mapping to tile names: Wenweia's UUID to Holidaze, Holidaze's to Holidaze, Metrafish's to Metrafish.
  - `map.get("085d0e5829d444aa837992a4568a59d6")` equals `"Holidaze"`, where `map` is `NameResolver.extractUuidToLegacyName(ROSTER)` and the key is Wenweia's uuid with dashes removed and lowercased.
  - `map.get("fa8aa7004538485fbf91325263606995")` equals `"Holidaze"`.
  - `map.get("bb171c6870804d02be7bcc2d5dcbcd82")` equals `"Metrafish"`.
- **`extractUuidToLegacyName_skipsMalformedAndUuidlessEntries`**: The map has only three entries; `Broken` (no member object) and `Nazzae` (no uuid) are absent.
  - `map.size()` equals `3`.
  - `map` does not contain the value `"Broken"`.
  - `map` does not contain the value `"OldNazzae"`.
- **`extractNameIndex_registersBothTheCurrentAndTheLegacyForm`**: Lowercase keys `wenweia` and `holidaze` both map to Holidaze, and `metrafish` maps to Metrafish.
  - `index.get("wenweia")` equals `"Holidaze"`, where `index` is `NameResolver.extractNameIndex(ROSTER)`.
  - `index.get("holidaze")` equals `"Holidaze"`.
  - `index.get("metrafish")` equals `"Metrafish"`.
- **`extractNameIndex_keysAreLowercased`**: The key `wenweia` exists and the raw-case key `Wenweia` does not.
  - `index` contains the key `"wenweia"`.
  - `index` does not contain the key `"Wenweia"`.
- **`extractNameIndex_foldsWithLocaleRootSoATurkishClientIndexesTheSameKeys`**: With the default locale set to Turkish, a one-member payload whose name starts with a capital `I` (`Ironclad`, no legacy name) is indexed under the ASCII key `ironclad`, never the dotless-i key a default-locale fold would give (`I` → U+0131).
  - With the default locale set to Turkish (`tr`) for this test: `index.get("ironclad")` equals `"Ironclad"`, where `index` is `extractNameIndex` over `{"members": {"chief": {"Ironclad": {"uuid": "x"}}}}`.
  - With the same locale: `index` does not contain the key `"ıronclad"` (the dotless-i form).
- **`extractNameIndex_malformedEntriesStillGetAnEntry`**: The index maps `broken` to `Broken` even though its payload value is not an object.
  - `NameResolver.extractNameIndex(ROSTER).get("broken")` equals `"Broken"`.
- **`findLegacyName_resolvesACurrentNameToItsLegacyName`**: Looking up `Wenweia` returns Holidaze.
  - `NameResolver.findLegacyName(ROSTER, "Wenweia")` equals `"Holidaze"`.
- **`findLegacyName_isCaseInsensitiveOnBothSides`**: `wenweia` and `WENWEIA` both resolve to Holidaze.
  - `NameResolver.findLegacyName(ROSTER, "wenweia")` equals `"Holidaze"`.
  - `NameResolver.findLegacyName(ROSTER, "WENWEIA")` equals `"Holidaze"`.
- **`findLegacyName_acceptsALegacyNameVerbatim`**: Looking up `metrafish` returns `Metrafish`, the payload's spelling.
  - `NameResolver.findLegacyName(ROSTER, "metrafish")` equals `"Metrafish"`.
- **`findLegacyName_payloadOrderDecidesACollisionBetweenALegacyAndACurrentName`**: In a payload where `Holidaze` is Wenweia's legacy name (owner bucket) and the current name of a chief whose own legacy name is `OldHolidaze`, looking up `holidaze` returns Holidaze: the walk stops at the first hit in document order, so the owner's legacy match wins over the chief's current-name match, which would answer `OldHolidaze`.
  - `NameResolver.findLegacyName(collision, "holidaze")` equals `"Holidaze"`, where `collision` is `{"members": {"owner": {"Wenweia": {"legacyName": "Holidaze"}}, "chief": {"Holidaze": {"legacyName": "OldHolidaze"}}}}`.
- **`findLegacyName_skipsMalformedEntriesSoTheirNameFallsBackToTheInput`**: Looking up `broken` returns `broken` unchanged (input case), because the malformed entry is skipped.
  - `NameResolver.findLegacyName(ROSTER, "broken")` equals `"broken"`; the malformed `Broken` entry is never matched, so the input is returned unchanged.
- **`findLegacyName_unknownInputIsReturnedUnchanged`**: An unknown name `Nobody` is returned as given.
  - `NameResolver.findLegacyName(ROSTER, "Nobody")` equals `"Nobody"`.
- **`malformedPayloadsYieldEmptyResultsRatherThanThrowing`**: For six bad bodies (empty, non-JSON, `[]`, `{}`, `members` as a number, rank as a number), the extractors return empty results and `findLegacyName` returns its input.
  - For each `body` in `""`, `"not json at all"`, `"[]"`, `"{}"`, `{"members": 7}`, `{"members": {"owner": 3}}`: `NameResolver.extractAllLegacyNames(body)` equals `[]`.
  - For each `body` in the same six payloads: `NameResolver.extractUuidToLegacyName(body)` equals `{}`.
  - For each `body` in the same six payloads: `NameResolver.extractNameIndex(body)` equals `{}`.
  - For each `body` in the same six payloads: `NameResolver.findLegacyName(body, "Wenweia")` equals `"Wenweia"`.
- **`nullPayloadIsAlsoFailOpen`**: A null body gives an empty list from `extractAllLegacyNames` and returns the input from `findLegacyName`.
  - `NameResolver.extractAllLegacyNames(null)` equals `[]`.
  - `NameResolver.findLegacyName(null, "Wenweia")` equals `"Wenweia"`.
- **`theTotalBucketIsSkippedByName`**: The `total` bucket contributes no name, and a bucket literally named `total` is skipped whatever it contains.
  - `NameResolver.extractAllLegacyNames(ROSTER)` does not contain `"total"`.
  - `NameResolver.extractAllLegacyNames(...)` on `{"members": {"total": {"Metrafish": {"legacyName": "A"}}}}` equals `[]`.

### `NoAspectsFilterTest`

Test: [`NoAspectsFilterTest.java`](../src/test/java/org/wynnvets/distribute/recipients/NoAspectsFilterTest.java) · Subject: [`NoAspectsFilter`](../src/client/java/org/wynnvets/distribute/recipients/NoAspectsFilter.java)

`NoAspectsFilter` builds the set of tile names excluded from aspect distribution: it parses an opt-out list of UUIDs, then translates them to legacy names using the guild roster. The suite pins `parseUuids` and `buildExcludedNames`, plus the ungated arm of `fetchExcludedLegacyNames`, which makes no request. Both halves fail open, so an empty exclude set means nobody is filtered. The tests use package-private seams with hand-written JSON and dashed or normalised UUID constants, and never call the gated network arm.

- **`fetchExcludedLegacyNames_ungated_isAnEmptySetAlreadyComplete`**: With gating off, the returned future is already done and holds an empty set.
  - `excluded.isDone()` is true, where `excluded` is `NoAspectsFilter.fetchExcludedLegacyNames(false)`.
  - `excluded.join()` equals `Set.of()`.
- **`parseUuids_normalisesEveryEntry`**: A dashed uppercase UUID in the payload comes back as a lowercase undashed one.
  - `uuids` (`NoAspectsFilter.parseUuids` on a one-entry array whose `uuid` is `BB171C68-7080-4D02-BE7B-CC2D5DCBCD82`) equals `Set.of("bb171c6870804d02be7bcc2d5dcbcd82")`.
- **`parseUuids_dedupesAcrossSpellings`**: The same UUID listed dashed and undashed collapses to one entry.
  - `uuids` equals `Set.of("bb171c6870804d02be7bcc2d5dcbcd82")`, for an input listing the same account dashed and undashed.
- **`parseUuids_skipsEntriesWithNoUsableUuid`**: Entries with a missing, null or empty uuid, plus a string and a number, are skipped while a valid neighbour is kept.
  - `uuids` equals `Set.of("fa8aa7004538485fbf91325263606995")`, for an input array holding `{"username": "NoUuid"}`, `{"uuid": null}`, `{"uuid": ""}`, the string `"not an object"`, the number `123`, and `{"uuid": "fa8aa700-4538-485f-bf91-325263606995"}`.
- **`parseUuids_failsOpenOnAnythingThatIsNotAJsonArray`**: Empty, non-JSON, `{}`, an object wrapping an empty array, `null`, a string, a number and a null argument all return an empty set.
  - For each `body` in `""`, `"not json"`, `"{}"`, `{"uuids": []}`, `"null"`, `"a string"` (a JSON string), `"7"`: `NoAspectsFilter.parseUuids(body)` equals `Set.of()`.
  - `NoAspectsFilter.parseUuids(null)` equals `Set.of()`.
- **`parseUuids_emptyArrayIsAnEmptySetNotAFailure`**: `[]` returns an empty set.
  - `NoAspectsFilter.parseUuids("[]")` equals `Set.of()`.
- **`buildExcludedNames_translatesUuidsToTileNames`**: Two opted-out UUIDs map to OldMetrafish and Holidaze, and a third roster member is not included.
  - `names` (`NoAspectsFilter.buildExcludedNames(uuids, map)`, with `uuids` = `{"bb171c6870804d02be7bcc2d5dcbcd82", "fa8aa7004538485fbf91325263606995"}` and `map` = those two keys mapped to `"OldMetrafish"` and `"Holidaze"`, plus `"085d0e5829d444aa837992a4568a59d6"` mapped to `"Wenweia"` and not in `uuids`) equals `Set.of("OldMetrafish", "Holidaze")`.
- **`buildExcludedNames_dropsUuidsThatAreNotInTheCurrentGuild`**: An opted-out UUID missing from the roster map is silently ignored.
  - `names` equals `Set.of("OldMetrafish")`, for `uuids` = `{"bb171c6870804d02be7bcc2d5dcbcd82", "deadbeefdeadbeefdeadbeefdeadbeef"}` and `map` = `{"bb171c6870804d02be7bcc2d5dcbcd82": "OldMetrafish"}`.
- **`buildExcludedNames_collapsesTwoUuidsSharingATileName`**: Two UUIDs mapping to the same name `Nazzae` produce a one-element set.
  - `names` equals `Set.of("Nazzae")`, for two uuids that both map to `"Nazzae"`.
- **`buildExcludedNames_failsOpenWhenEitherSideIsEmpty`**: An empty UUID set, an empty roster map, or both, yields an empty result.
  - `NoAspectsFilter.buildExcludedNames(Set.of(), {"bb171c6870804d02be7bcc2d5dcbcd82": "A"})` is empty.
  - `NoAspectsFilter.buildExcludedNames({"bb171c6870804d02be7bcc2d5dcbcd82"}, Map.of())` is empty.
  - `NoAspectsFilter.buildExcludedNames(Set.of(), Map.of())` is empty.
- **`buildExcludedNames_lookupIsExactSoBothSidesMustBeNormalised`**: A dashed UUID and an uppercase map key each fail to match the normalised entry, so the result is empty.
  - `NoAspectsFilter.buildExcludedNames({"BB171C68-7080-4D02-BE7B-CC2D5DCBCD82"}, {"bb171c6870804d02be7bcc2d5dcbcd82": "OldMetrafish"})` equals `Set.of()`; the dashed key does not match.
  - `NoAspectsFilter.buildExcludedNames({"bb171c6870804d02be7bcc2d5dcbcd82"}, {uppercase of "bb171c6870804d02be7bcc2d5dcbcd82": "OldMetrafish"})` equals `Set.of()`; the case-mismatched key does not match. The uppercase form is `NORMALISED.toUpperCase(Locale.ROOT)`.
- **`parseUuidsFeedsBuildExcludedNamesWithoutFurtherNormalisation`**: Parsing a dashed UUID and passing the result straight to `buildExcludedNames` finds `OldMetrafish` in a normalised-key map.
  - `NoAspectsFilter.buildExcludedNames(uuids, {"bb171c6870804d02be7bcc2d5dcbcd82": "OldMetrafish"})` equals `Set.of("OldMetrafish")`, where `uuids` is `parseUuids` of a one-entry array whose `uuid` is `BB171C68-7080-4D02-BE7B-CC2D5DCBCD82`.

## `org.wynnvets.extras`

### `ExtrasCommandsTest`

Test: [`ExtrasCommandsTest.java`](../src/test/java/org/wynnvets/extras/ExtrasCommandsTest.java) · Subject: [`ExtrasCommands`](../src/client/java/org/wynnvets/extras/ExtrasCommands.java)

`ExtrasCommands` builds `/wv extras`. The suite pins that every node, `extras`, `sudoku`, `panorama` and `emotes`, and the `on` and `off` under the last two, runs when typed bare, and that no `requires` gates any of them. A node with no command of its own makes Brigadier report an unknown command, and Fabric forwards such a client command to the server, so a bare `/wv extras` would leave the client instead of printing its usage line. Several `/wv` subtrees are gated on the player's guild standing; this one is open to everyone. The tree is built with an `extras()` helper (`ExtrasCommands.buildCommandTree().build()`), and `names(node)` lists a node's child names in order. The commands themselves are not run, since an answer goes through Wynntils' chat.

- **`bothNodesRunWhenTypedBare`**: `extras` and its `sudoku` child each have a command of their own.
  - `extras.getName()` equals `"extras"`.
  - `extras.getCommand()` is not null: a bare `extras` prints its usage line.
  - `sudoku` (`extras.getChild("sudoku")`) is not null.
  - `sudoku.getCommand()` is not null: `sudoku` opens the board.
- **`thePanoramaAndItsOnAndOffRunWhenTypedBare`**: `panorama` and its `on` and `off` each have a command of their own, and the two have no children.
  - `panorama` (`extras().getChild("panorama")`) is not null.
  - `panorama.getCommand()` is not null: a bare `panorama` says whether it is on.
  - `names(panorama)` equals `List.of("on", "off")`.
  - For each `leaf` in `on` and `off`: `panorama.getChild(leaf).getCommand()` is not null.
  - For each `leaf` in `on` and `off`: `names(panorama.getChild(leaf))` equals `List.of()`.
- **`theEmotesAndTheirOnAndOffRunWhenTypedBare`**: `emotes` and its `on` and `off` each have a command of their own, and the two have no children.
  - `emotes` (`extras().getChild("emotes")`) is not null.
  - `emotes.getCommand()` is not null: a bare `emotes` says whether they are on.
  - `names(emotes)` equals `List.of("on", "off")`.
  - For each `leaf` in `on` and `off`: `emotes.getChild(leaf).getCommand()` is not null.
  - For each `leaf` in `on` and `off`: `names(emotes.getChild(leaf))` equals `List.of()`.
- **`everyoneCanPlay_soNothingGatesTheTree`**: No node has a requirement that can fail.
  - `extras.getRequirement().test(null)` is true.
  - `sudoku`'s `getRequirement().test(null)` is true.
  - For each `toggle` in `panorama` and `emotes`: `extras.getChild(toggle).getRequirement().test(null)` is true.
  - For each `toggle` in `panorama` and `emotes`, and each `leaf` in `on` and `off`: `extras.getChild(toggle).getChild(leaf).getRequirement().test(null)` is true.

## `org.wynnvets.extras.emotes`

### `EmotesCommandTest`

Test: [`EmotesCommandTest.java`](../src/test/java/org/wynnvets/extras/emotes/EmotesCommandTest.java) · Subject: [`EmotesCommand`](../src/client/java/org/wynnvets/extras/emotes/EmotesCommand.java)

`EmotesCommand` builds `/wv extras emotes`, with `on` and `off`. The suite pins the text and the colour of the reply, `EmotesCommand.line(on)` (a package-private seam). The tree is `ExtrasCommandsTest`'s, and the command itself is not run: it writes the stored setting and answers through Wynntils' chat.

- **`eachAnswerSaysWhetherTheyAreOnAndThatOnlyVetsChatGetsThem`**: `line(true).getString()` equals "Emotes are on: emoji, and emoji names between colons, draw as Noto Emoji in vets chat." and `line(false).getString()` equals "Emotes are off: vets chat shows emoji as the server sends them."
- **`bothAnswersAreGreen`**: For each of on and off, `line(on).getStyle().getColor()` equals `TextColor.fromLegacyFormat(ChatFormatting.GREEN)`.
- **`noAnswerHoldsAWordBetweenColons_whichWouldReadAsAShortcode`**: For each of on and off, the text does not match `.*:[A-Za-z0-9_+-]+:.*`.

## `org.wynnvets.extras.panorama`

### `PanoramaCommandTest`

Test: [`PanoramaCommandTest.java`](../src/test/java/org/wynnvets/extras/panorama/PanoramaCommandTest.java) · Subject: [`PanoramaCommand`](../src/client/java/org/wynnvets/extras/panorama/PanoramaCommand.java)

`PanoramaCommand` builds `/wv extras panorama`, with `on` and `off`. The suite pins the text and the colour of the reply, `PanoramaCommand.line(on, retro, failed, download)`, where `download` is a `PanoramaDownloads.State`. The tree is `ExtrasCommandsTest`'s, and the command itself is not run: it reads the stored setting and answers through Wynntils' chat. Two private helpers read the line: `text(on, retro, failed, download)` is `line(...).getString()`, and `colour(line)` is the colour of its style.

- **`eachAnswerSaysWhetherItIsOnAndWhatKeepsItFromShowing`**: With its faces here, the reply says whether Vetlas is on and, when it is, whether a failure this session or retro keeps it from showing.
  - `text(true, false, false, HERE)` equals "The Vetlas panorama is on: it shows behind the main menu."
  - `text(true, true, false, HERE)` equals "The Vetlas panorama is on, and shows once retro is off."
  - `text(true, false, true, HERE)` equals "The Vetlas panorama is on, but could not be drawn: it returns after a restart."
  - `text(true, true, true, HERE)` equals the same: a failure outranks retro.
  - `text(false, false, false, HERE)` equals "The Vetlas panorama is off."
  - `text(false, true, true, FAILED)` equals "The Vetlas panorama is off.": off says nothing of retro, a failure or the download.
- **`untilItsFacesAreHereTheAnswerSaysSo`**: The download's state changes the reply while Vetlas is on.
  - `text(true, false, false, DOWNLOADING)` equals "The Vetlas panorama is on: it shows behind the main menu once it is downloaded."
  - `text(true, false, false, MISSING)` equals the same: turning it on starts the download, so missing is about to be downloading.
  - `text(true, true, false, DOWNLOADING)` equals "The Vetlas panorama is on, and shows once retro is off.": retro outranks a download still running.
  - `text(true, false, false, FAILED)` equals "The Vetlas panorama is on, but could not be downloaded or read: the next start-up tries again."
  - `text(true, true, false, FAILED)` equals the same: a failed download outranks retro.
  - `text(true, false, true, FAILED)` equals "The Vetlas panorama is on, but could not be drawn: it returns after a restart.": a failure to draw outranks a failed download.
- **`aFailureIsColouredAsRetroColoursItsOwn`**: The reply is red for a failure to draw, yellow for a failed download and green otherwise.
  - `colour(PanoramaCommand.line(true, false, true, HERE))` equals `TextColor.fromLegacyFormat(ChatFormatting.RED)`: stopped for the session.
  - `colour(PanoramaCommand.line(true, false, false, FAILED))` equals `TextColor.fromLegacyFormat(ChatFormatting.YELLOW)`: a failed download.
  - `colour(PanoramaCommand.line(true, false, false, HERE))` equals `TextColor.fromLegacyFormat(ChatFormatting.GREEN)`.

## `org.wynnvets.extras.sudoku`

### `SudokuBoardTest`

Test: [`SudokuBoardTest.java`](../src/test/java/org/wynnvets/extras/sudoku/SudokuBoardTest.java) · Subject: [`SudokuBoard`](../src/client/java/org/wynnvets/extras/sudoku/SudokuBoard.java), [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java)

`SudokuBoard` is one player's board for one day, and `SudokuGrid` the rules and solver over its digits, reached through the board. The suite pins the cells and fills, the rule check, pencil marks and hints, the status line, the stored form and the board a reopen picks, with the board it keeps aside. `SudokuScreen`, which draws it and owns the geometry and keys, cannot load under the harness. `oneBlank()` is a board of a known `SOLUTION` with only the top-left cell, whose digit is 5, left to enter, `solved()` is that board solved, `unsentSolve(day)` the same of another day, and `mark(board, cell, digit)` toggles one mark through `toggleNotes`, as a number key does with one cell selected.

- **`aFreshBoard_holdsItsGivensAndNoTimes`**: A new board is its puzzle, with no time on it.
  - `day()` equals `DAY` and `grid()` equals `GIVENS`.
  - `cell(0)` equals 5 and `isGiven(0)` is true.
  - `cell(2)` equals 0 and `isGiven(2)` is false.
  - `seconds()` and `activeMs()` equal 0, and `isSolved()` is false.
- **`fillSeconds_roundsUpAndIsNeverZero`**: A fill is the time rounded up, at least 1.
  - `fillSeconds` of 0, 1 and 1000 equals 1.
  - `fillSeconds(1001)` equals 2 and `fillSeconds(204_500)` equals 205.
- **`anEntryIsStampedWithTheBankedTime_andIsNotAGiven`**: `set` stamps the cell with the banked time.
  - With 4200 ms banked, `set(2, 4)` is true.
  - `cell(2)` equals 4, `fill(2)` equals 5, `isGiven(2)` is false and `seconds()` equals 5.
- **`anEntryInTheFirstSecond_stillIsNotAGiven`**: An entry at 0 ms gets a fill of 1.
  - `set(2, 4)` is true, `fill(2)` equals 1 and `isGiven(2)` is false.
- **`settingACellAgain_takesTheLaterTime`**: A cell keeps the time it was last set.
  - With the cell already set and 9000 ms banked, `set(2, 7)` is true.
  - `cell(2)` equals 7 and `fill(2)` equals 9.
- **`theSameDigitAgain_changesNothing`**: Retyping a cell's digit keeps its time.
  - With 9000 ms banked, `set(2, 4)` over a 4 is false and `fill(2)` stays 1.
- **`clearingACell_blanksItAndItsTime`**: Digit 0 clears a cell.
  - `set(2, 0)` is true, `cell(2)` and `fill(2)` equal 0, and `grid()` equals `GIVENS`.
  - A second `set(2, 0)` is false.
- **`aGiven_ignoresInput`**: A given cannot be changed or cleared.
  - `set(0, 9)` and `set(0, 0)` are false.
  - `cell(0)` equals 5 and `grid()` equals `GIVENS`.
- **`aCompleteValidBoard_solves`**: A full board that obeys the rules solves.
  - `trySolve()` and `isSolved()` are true, and `grid()` equals `SOLUTION`.
- **`aBoardWithABlank_doesNotSolve`**: A blank fails the rule check.
  - `oneBlank().trySolve()` is false.
- **`aFullBoardThatBreaksARow_doesNotSolve`**: A wrong last digit leaves the board in play, and the rows are checked on their own.
  - After `set(0, 4)`, `trySolve()` and `isSolved()` are false, and `status()` equals `Not solved yet`.
  - A full board whose every row is its solution row's first three digits three times over, so its columns and boxes are whole and only its rows repeat a digit, does not solve.
- **`aFullBoardWithOnlyItsBoxesBroken_doesNotSolve`**: The boxes are checked on their own.
  - On a Latin square, each row the one above shifted by one, `trySolve()` is false.
- **`aFullBoardWithOnlyItsColumnsBroken_doesNotSolve`**: The columns are checked on their own.
  - On the solution's top three rows three times over, whose rows and boxes are whole, `trySolve()` is false.
- **`aSolvedBoard_ignoresInputAndDoesNotSolveTwice`**: A solved board is finished.
  - `set(0, 4)`, `set(0, 0)` and `trySolve()` are false, and `grid()` equals `SOLUTION`.
- **`aMark_togglesOnABlank`**: A pencil mark toggles, one digit at a time.
  - After marking 4 and 9 on a blank, `hasNote` is true for both and false for 5; toggling 4 again leaves only 9.
- **`aMark_stampsNoTimeAndLeavesTheCellBlank`**: A mark is not an entry.
  - With 9000 ms banked, `cell(2)`, `fill(2)` and `seconds()` stay 0.
- **`aMark_ignoresAGivenAnEntryAndASolvedBoard`**: Only a blank takes a mark.
  - A mark is refused on a given, on an entry and on a solved board, and no mark appears.
- **`settingADigit_clearsTheCellsNotes`**: A digit replaces a cell's marks.
  - After `set(2, 1)` the marks are gone, and clearing the digit does not bring them back.
- **`settingADigit_takesItOutOfTheMarksAroundIt`**: A digit comes out of the marks in its row, column and box.
  - After `set(2, 4)`, the 4s marked in cells 3, 11 and 29 are gone, the 4 in cell 30 stays, and cell 3's 9 stays.
- **`toggleNotes_addsToEveryBlankUnlessAllHaveIt`**: Several cells take one mark together.
  - Over blanks 3 and 30 and given 0, the first call marks both blanks and not the given, the second clears both, and with only one marked a call marks both.
- **`toggleNotes_withNoBlankOrOnASolvedBoard_changesNothing`**: A mark needs a blank to land on.
  - `toggleNotes` is false over a given, an entry and a given, and false on a solved board.
- **`fillNotes_pencilsEachBlankWithItsOpenDigits`**: A fills every blank with its open digits.
  - Cell 2 ends with exactly 1, 2 and 4 marked, its own 9 replaced; a given gets none; a second call and a solved board change nothing.
- **`hintCell_pointsAtAWrongEntryFirst`**: A wrong entry is the first hint.
  - With a wrong 1 at cell 2 and a right 6 at cell 3, `hintCell()` is 2, and `isWrong` is true for 2 only.
- **`hintCell_pointsAtABlankThatOneDigitFills`**: Otherwise a hint is a blank only one digit can fill.
  - The hinted cell is blank, and once the board is pencilled with its open digits, it has one digit open or a digit noted in no other cell of its row, its column or its box.
  - `isForced` is true of it, and it takes its solution digit as a right entry.
- **`hintCell_withNoForcedBlank_pointsAtTheFirstWithFewestDigitsOpen`**: With no such blank, a hint is the first blank with fewest digits open.
  - On Arto Inkala's puzzle, which no single starts, `hintCell()` is 69, the first blank with two open, and `isForced(69)` is false.
- **`hintCell_isMinusOneOnASolvedBoard`**: A solved board has no hint.
  - `hintCell()` is -1.
- **`clearingABlank_clearsItsNotes_andOnlyThenChangesTheBoard`**: Backspace on a blank clears its marks.
  - `set(2, 0)` is false with no marks, true with some, and false again afterwards.
- **`notes_surviveTheStoredForm`**: Marks survive `toJson` and `fromJson`.
  - The marked digits read true and an unmarked one false.
- **`aBoardStoredBeforeNotes_readsWithNone`**: Progress saved before pencil marks still loads.
  - JSON with no `notes` key reads as the same grid with no marks.
- **`badNotes_readAsNoBoard`**: Marks the class could not have written drop the board.
  - The wrong length, a bit that is no digit and a mark on a given each read as null.
- **`aReplacedPuzzle_startsFreshAndTakesItsResultOffTheStreak`**: The same day with other digits is a new board.
  - The new board has the new digits and no marks, and its streak is the stored one, less one if that board had a rank.
- **`anUnsentBoardOfAReplacedPuzzle_doesNotHoldUpTheNewOne`**: The server can never take a replaced puzzle's board, so it is not kept for sending.
  - A solved, unsent board with other digits on the same day gives a new, unsolved board of the new digits, with nothing kept aside.
- **`aReplacedPuzzle_keepsWhatItHeldAside`**: Replacing today's puzzle does not drop yesterday's result.
  - A board keeping a `2026-10-31` solve aside, replaced by other digits on its own day, gives a board that keeps the same solve aside.
- **`number_countsDaysFromTheFirstPuzzle`**: A puzzle's number counts days from the first.
  - `2026-11-02` is 1, `2026-12-01` is 30 and a day that is not a date is 0.
- **`ribbon_showsTheStreakOrThatThePlayerIsUnlinked`**: The ribbon names the number, then the streak or "Unlinked".
  - `ribbon(true)` equals `No. 12 - Streak 3` and `ribbon(false)` equals `No. 12 - Unlinked`.
- **`secondsToNextPuzzle_countsToFourInHalifaxAfterItsDay`**: The wait runs to 04:00 Halifax after the board's day, across a clock change.
  - The day's own 04:00 waits a day, its last minute waits 60 s, and the day the clocks go back waits 25 hours.
- **`secondsToNextPuzzle_runsLongOnTheFirstPuzzleAndStopsAtZero`**: The first puzzle's longer run shows, and a wait never goes negative.
  - Day `2026-11-02` at noon on the 1st waits 40 hours, later than its end waits 0, and a day that is not a date waits 0.
- **`role_withNoSelection_isGivenEntryOrEmpty`**: With nothing selected, a cell is what it holds.
  - A puzzle digit is `GIVEN`, a set digit `ENTRY` and a blank `EMPTY`.
- **`role_marksTheSelectionItsPeersAndMatchingDigits`**: The selection lights up its row, column, box and digit.
  - The selected cell is `SELECTED`, and blanks in its row, box and column are `PEER`; a blank elsewhere stays `EMPTY`.
  - With a 5 selected, another 5 is `SAME_DIGIT` and a 3 stays `GIVEN`.
- **`role_marksARepeatedDigitOnBothCells`**: A repeat marks every copy, under the selection.
  - After `set(2, 5)` beside a given 5, both cells are `CONFLICT`, and cell 2 is `SELECTED` once selected.
- **`aStoredResult_survivesTheStoredForm`**: The rank and streak survive the stored form.
  - After `toJson` and `fromJson`, `status()` equals `Solved, rank 4` and `ribbon(true)` equals `No. 0 - Streak 9`.
- **`aNewBoard_carriesOnlyYesterdaysStreak`**: A streak carries over one day and no further.
  - From a ranked streak of 5, the next day's ribbon reads `Streak 5`, and the day after that reads `Streak 0`.
- **`aDayWithNoRankedResult_breaksTheStreak`**: A day left unsolved carries nothing on.
  - The day after a ranked streak of 5 reads `Streak 5`; left unsolved, the day after it reads `Streak 0`.
- **`status_followsTheBoard`**: The status line tracks the result.
  - A board in play gives an empty status.
  - A solved board has `isUnsent()` true and status `Solved, not sent`.
  - After `markSubmitted()`, `isUnsent()` is false and the status is `Solved`.
- **`status_namesTheRankOnceTheServerGaveOne`**: A sent board with a rank says so.
  - After `recordResult(2, 7)`, `status()` equals `Solved, rank 2`.
- **`anUnsolvedBoard_isNotUnsent`**: Only a solved board can be unsent.
  - `oneBlank().isUnsent()` is false.
- **`aBoardRoundTrips`**: The stored form keeps a board in play.
  - `fromJson(toJson())` is not null, with the same `day()` and `grid()`.
  - `fill(2)` equals 5 and `activeMs()` equals 4200.
  - `isGiven(2)` is false, `isGiven(0)` is true and `isSolved()` is false.
- **`aSolvedBoardRoundTrips_withItsResultState`**: The stored form keeps the result state.
  - A solved board reads back with `isUnsent()` true.
  - After `markSubmitted()` it reads back with `isSolved()` true and `isUnsent()` false.
- **`theStoredForm_holdsTheDocumentedKeys`**: The stored form is the documented object.
  - `oneBlank().toJson()` equals `{"day":…,"cells":…,"fills":[…],"activeMs":0,"solved":false,"submitted":false,"rank":0,"streak":0,"notes":[…]}`, keys in that order, with no `aside` while nothing is kept aside.
- **`nothingStored_readsAsNull`**: Nothing stored is no board.
  - `fromJson(null)` and `fromJson("")` are null.
- **`textThatIsNoBoard_readsAsNull`**: Text that is not a board is no board.
  - `fromJson` is null for: broken JSON, `[]`, `{}`, no `day`, no `cells`, no `fills`, short `cells`, short `fills`, a null in `fills`, and a negative `activeMs`.
- **`aTimeOnABlankOrBelowZero_readsAsNull`**: The fills must fit the cells.
  - `fromJson` is null for a board with a time on a blank, and for one with a time below zero.
- **`aStoredSolvedBoardThatBreaksTheRules_readsAsNull`**: `solved` is not taken on trust.
  - `fromJson` of `ONE_BLANK` marked `solved: true` is null.
- **`nothingStored_opensANewBoard`**: With no stored board, a new one opens.
  - `forOpening(null, DAY, GIVENS, true)` has `day()` `DAY` and `grid()` `GIVENS`.
- **`todaysBoard_carriesOn_finishedOrNot`**: Today's board is the one that opens.
  - `forOpening` returns the same instance for a board in play and for a finished one, with `canStillSend` false.
- **`anOlderBoardWithNoUnsentSolve_isDropped`**: An older board with nothing to send gives way.
  - For an older board in play, `forOpening` returns a different board, of `DAY`.
  - For an older board solved and sent, `forOpening` returns a board of `DAY`.
- **`anOlderUnsentSolve_isKeptAsideOnlyWhileItCanStillGoOut`**: An unsent solve never holds up the new day, and waits beside it while it can still be sent.
  - With `canStillSend` true, `forOpening` returns a board of `DAY` with `GIVENS`, keeping the same instance aside.
  - With `canStillSend` false, the board it returns keeps nothing aside.
- **`aBoardKeptAside_dropsWhatItHadKeptAside`**: Only one day waits aside.
  - Yesterday's board, itself keeping the day before's solve aside, is solved and unsent; today's board keeps yesterday's aside, which no longer keeps anything.
- **`aBoardKeptAside_survivesTheStoredForm`**: The board kept aside is stored with the board keeping it.
  - Read back, the board is of `DAY` and keeps an unsent solve of `2026-10-31` with the grid `SOLUTION`.
- **`aStoredAsideThatIsNotAnUnsentSolve_readsAsNoBoard`**: An aside the class could not have written drops the board.
  - With an unsent solve spliced in as `aside` the board reads; with an unsolved board or a sent one in its place it reads as null.
- **`settlingAnAside_carriesOnItsStreakAndLetsItGo`**: Once yesterday's result is in, today's board takes its streak.
  - Today's board starts at `Streak 0` with yesterday's unsent solve aside, and `settleAside()` keeps it while it is unsent.
  - After yesterday's board is submitted with `recordResult(2, 6)`, `settleAside()` lets it go and today's ribbon reads `Streak 6`.
- **`settlingAnAside_takesNoStreakOverTheBoardsOwnResult`**: The board's own result is the newer streak.
  - With today's `recordResult(1, 9)` and yesterday's `recordResult(2, 6)`, `settleAside()` lets yesterday's go and the ribbon still reads `Streak 9`.
- **`aStoredBoardOfTheSameDayWithOtherGivens_isDropped`**: A stored board must be of the puzzle on offer.
  - `forOpening` returns a different board, whose `grid()` equals `GIVENS`.
- **`theGivensOfAStoredBoardWithEntries_stillMatchTheirPuzzle`**: Entries do not count as givens when a stored board is matched against its puzzle.
  - A board with an entry, read back, is returned as the same instance by `forOpening`.

### `SudokuClientTest`

Test: [`SudokuClientTest.java`](../src/test/java/org/wynnvets/extras/sudoku/SudokuClientTest.java) · Subject: [`SudokuClient`](../src/client/java/org/wynnvets/extras/sudoku/SudokuClient.java)

`SudokuClient` is the sudoku's traffic with the server. The suite pins the puzzle parse, the frame's fields, who can send what, and the chat lines and board state a reply turns into. The network send and the stored copy are not exercised, since they go through the socket and `VetsConfig`. `solved()` is a board solved by one entry, 205 seconds in.

- **`parsePuzzle_readsTheThreeFields`**: A good body gives a puzzle.
  - `day()`, `givens()` and `difficulty()` equal the body's.
  - `difficultyLabel()` equals `Medium` for `medium`.
- **`parsePuzzle_answersNullForABodyThatIsNotOne`**: Anything else gives `null`.
  - `parsePuzzle` is null for: an empty body, broken JSON, `[]`, `{}`, no or an empty `day`, no `givens`, short `givens`, `givens` with a non-digit, and no or an empty `difficulty`.
- **`submitFields_holdTheDayTheGridAndTheFills`**: The frame carries only what the server takes from the client.
  - The key set equals `day`, `grid`, `fills`.
  - `day` equals `DAY` and `grid` equals `SOLUTION`.
  - `fills` has 81 entries: the entry's 205, and 0 for each of the other 80 givens.
- **`sendState_readyOnAnAuthenticatedSession`**: An authenticated session can send.
  - `sendState(true, true, true, false)` equals `READY`.
- **`sendState_laterForAKeyHolderWithNoSocket`**: A key with the socket down waits, even one last rejected, since the next socket judges it afresh.
  - `sendState` of `(false, false, true, false)` and `(false, false, true, true)` equals `LATER`.
- **`sendState_laterForAKeyStillWaitingOnItsAuth`**: A key not rejected on a live socket waits, so its result is not dropped.
  - `sendState(false, true, true, false)` equals `LATER`.
- **`sendState_neverWithNoKeyOrARejectedKey`**: With no key, or a key rejected on a live socket, nothing can go.
  - `sendState` of `(false, false, false, false)`, `(false, true, false, false)` and `(false, true, true, true)` equals `NEVER`.
- **`anOkReply_printsTheTimeRankAndStreak_andFinishesTheBoard`**: A success prints the server's figures.
  - The lines equal `[Solved in 3:27. Rank 4, 12 day streak.]`, using the reply's `seconds` over the board's.
  - The line is green.
  - `isUnsent()` is false.
- **`aDuplicateReply_stillPrints`**: A duplicate is a success.
  - The lines equal `[Solved in 3:25. Rank 1, 2 day streak.]`.
  - `isUnsent()` is false.
- **`aFinalError_printsItsDetail_andFinishesTheBoard`**: `retry: false` ends the board's sending.
  - The lines equal `[Solved in 3:25., That puzzle's day is over.]`.
  - The second line is red.
  - `isUnsent()` is false.
- **`aRetryableError_keepsTheBoardUnsent_andHidesItsDetail`**: `retry: true` keeps the board.
  - The lines equal `[Solved in 3:25., Results send next time.]`.
  - `isUnsent()` is true.
- **`theClientsOwnErrorAcks_keepTheBoardUnsent`**: The client-built acks have no `retry` and count as retryable.
  - For each of the socket-down, drain, lost and timed-out acks: the lines equal `[Solved in 3:25., Results send next time.]` and `isUnsent()` is true.
- **`unsentLines_laterSaysItSendsNextTime`**: The line for a key holder off Wynncraft.
  - `unsentLines(solved(), LATER)` gives `[Solved in 3:25., Results send next time.]`.
- **`unsentLines_neverPointsAtTheDiscordCommand`**: The line for a player with no accepted key, naming the command as `~vetsmod`.
  - `unsentLines(solved(), NEVER)` gives `[Solved in 3:25., Link your Discord with ~vetsmod to submit results.]`.

### `SudokuGridTest`

Test: [`SudokuGridTest.java`](../src/test/java/org/wynnvets/extras/sudoku/SudokuGridTest.java) · Subject: [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java)

`SudokuGrid.solve` backtracks, and a hint asks it on the render thread about a puzzle a server sent. The suite pins that it still solves hard puzzles, and gives up on one that would take far too long. Every call is under `assertTimeoutPreemptively` with 10 s.

- **`aHardPuzzleIsSolvedAroundItsGivens`**: Three published hard puzzles, one of 17 givens and one made to be hard for a search that tries digits in order.
  - For each: `obeysTheRules(solved)` is true.
  - For each given: `solved` holds the same digit there.
- **`aPuzzleWithoutASolutionHasNone`**: Two ones in the first row.
  - `solve` is null.
- **`aPuzzleThatWouldTakeFarTooLongIsGivenUpOn`**: A puzzle without a solution that keeps a plain backtracking search busy for minutes.
  - `solve` is null, within the 10 s.

## `org.wynnvets.fetcher.lookup`

### `MojangCooldownTest`

Test: [`MojangCooldownTest.java`](../src/test/java/org/wynnvets/fetcher/lookup/MojangCooldownTest.java) · Subject: [`MojangCooldown`](../src/client/java/org/wynnvets/fetcher/lookup/MojangCooldown.java)

`MojangCooldown` is a static cooldown gate: after a 429 from the legacy Mojang endpoint, the lookup provider skips that host until the recorded cutoff passes. The suite pins the default state, the 60 second default, explicit durations, the rule that the longest cutoff wins, and `clear`. It reads the real wall clock and uses bounded ranges rather than exact values, and an `@AfterEach` clears the cooldown because the state is static.

- **`defaultState_notCoolingDown_remainingMsZero`**: With nothing recorded, `isCoolingDown()` is false and `remainingMs()` is 0.
  - `MojangCooldown.isCoolingDown()` is false on a fresh state (no 429 recorded; the `@AfterEach` clears it).
  - `MojangCooldown.remainingMs()` equals `0L`.
- **`record429_nullDuration_appliesDefault60s`**: Recording a null duration puts the gate in cooldown, with remaining time above 59,000 and at most 60,000 ms.
  - `MojangCooldown.isCoolingDown()` is true after `MojangCooldown.record429(null)`.
  - `remaining` (`MojangCooldown.remainingMs()` read straight after the record) is greater than `55_000L`, allowing five wall-clock seconds between record and read.
  - `remaining` is at most `60_000L` (the 60 s default for a null duration).
- **`record429_explicitDuration_applies`**: Recording 120 seconds gives remaining time above 60,000 and at most 120,000 ms.
  - `remaining` (after `record429(Duration.ofSeconds(120))`) is greater than `60_000L`.
  - `remaining` (same read) is at most `120_000L`.
- **`record429_longestWins_neverShortens`**: Recording 30 seconds then 5 seconds leaves more than 25,000 ms remaining, so the shorter record does not shrink the cutoff.
  - `remaining` (after `record429(30 s)` then `record429(5 s)`) is greater than `25_000L`, so the 5 s record did not shorten the 30 s cooldown.
- **`clear_resetsState`**: After a 60 second record, `clear()` returns the gate to not cooling down with 0 remaining.
  - `MojangCooldown.isCoolingDown()` is true after `record429(Duration.ofSeconds(60))`.
  - `MojangCooldown.isCoolingDown()` is false after `MojangCooldown.clear()`.
  - `MojangCooldown.remainingMs()` equals `0L` after `clear()`.

### `PlayerLookupTest`

Test: [`PlayerLookupTest.java`](../src/test/java/org/wynnvets/fetcher/lookup/PlayerLookupTest.java) · Subject: [`PlayerLookup`](../src/client/java/org/wynnvets/fetcher/lookup/PlayerLookup.java)

`PlayerLookup` runs a name through a provider cascade and, when nothing hits, reports why. The suite drives `runCascade(List, String)` with fake providers that return fixed `ProviderOutcome`s, and pins the failure reason for each mix of definite misses (`notFound`), transient misses and abstentions (`abstain`), from ordinary providers and from `authoritative()` ones (Mojang's two in production; `authoritative(...)` builds such a fake), and that a hit stops the cascade. The real providers' HTTP calls and `resolve`'s single-flight map are not covered. `run(...)` joins the cascade's future.

- **`allDefiniteMisses_endsPlayerNotFound`**: Three definite misses end the cascade `PLAYER_NOT_FOUND`.
  - `r.isSuccess()` is false.
  - `r.failureReason()` equals `FailureReason.PLAYER_NOT_FOUND`.
- **`vetsAbstains_othersDefinite_endsPlayerNotFound`**: One abstention among definite misses does not stop the cascade ending `PLAYER_NOT_FOUND`.
  - `r.failureReason()` equals `PLAYER_NOT_FOUND`, for providers answering definite, abstain, definite, definite.
- **`vetsTransient_othersDefinite_endsTransient`**: A transient miss among definite ones ends it `ALL_PROVIDERS_TRANSIENT`.
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for providers answering definite, transient, definite.
- **`anyTransientAmongOthers_endsTransient`**: With no authoritative definite miss, a late transient miss still ends it transient, whatever abstained before (in production the legacy Mojang cooldown, when Mojang Services did not answer 404).
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for providers answering definite, abstain, definite, transient.
- **`authoritativeDefinite_amongTransients_endsPlayerNotFound`**: An authoritative provider's definite miss ends the cascade `PLAYER_NOT_FOUND` at once, whatever the earlier providers answered (the live shape on 2026-10-25, when PlayerDB's and Ashcon's misses read as transient).
  - `r.failureReason()` equals `PLAYER_NOT_FOUND`, for providers answering definite, abstain, transient, transient, authoritative definite (`mojang-services`), authoritative transient (`mojang-legacy`).
  - The authoritative providers asked equal `["mojang-services"]`: the cascade stopped before `mojang-legacy`.
- **`authoritativeTransient_doesNotSettleIt`**: An authoritative provider that fails says nothing, so another provider's transient miss still ends it transient.
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for providers answering definite, transient, authoritative transient.
- **`authoritativeAbstain_doesNotSettleIt`**: An authoritative abstention does not settle it either.
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for providers answering transient, authoritative abstain.
- **`providersAreNotAuthoritativeByDefault`**: `LookupProvider.authoritative()` defaults to false.
  - `fake(NOT_FOUND).authoritative()` is false.
- **`allAbstain_endsTransient`**: A cascade where every provider abstained learned nothing, so it ends transient, not `PLAYER_NOT_FOUND`.
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for two abstaining providers.
- **`emptyCascade_endsTransient`**: A cascade with no providers ends transient.
  - `run().failureReason()` equals `ALL_PROVIDERS_TRANSIENT`.
- **`hitStopsCascade_andSkipsLaterProviders`**: A hit ends the cascade with that result, and later providers are not asked.
  - `r.isSuccess()` is true.
  - `r.uuid()` equals the hit's uuid `ID`.
  - `r.failureReason()` is null.
  - The providers asked equal `["first", "second"]`, for providers answering definite, hit, definite.
- **`providerThrowing_countsTransient`**: A provider whose future fails counts as a transient miss.
  - `r.failureReason()` equals `ALL_PROVIDERS_TRANSIENT`, for providers answering definite, a failed future, definite.
- **`providerThrowingSynchronously_countsTransient_andTheCascadeGoesOn`**: A provider whose `lookup` throws instead of returning a future (as `MojangLegacyProvider` once did for a name with a space) counts as one transient miss, and the providers after it are still asked.
  - For definite, throwing, definite: `ALL_PROVIDERS_TRANSIENT`.
  - For transient, throwing, authoritative definite: `PLAYER_NOT_FOUND`.
- **`outcomeFlags_areMutuallyExclusive`**: The three miss outcomes set exactly their own flag.
  - `notFound()`: `isDefiniteMiss()` is true and `isAbstain()` is false.
  - `transientMiss()`: both are false.
  - `abstain()`: `isDefiniteMiss()` is false, `isAbstain()` is true and `isHit()` is false.

## `org.wynnvets.fetcher.lookup.providers`

### `PlayerDbProviderTest`

Test: [`PlayerDbProviderTest.java`](../src/test/java/org/wynnvets/fetcher/lookup/providers/PlayerDbProviderTest.java) · Subject: [`PlayerDbProvider`](../src/client/java/org/wynnvets/fetcher/lookup/providers/PlayerDbProvider.java)

`PlayerDbProvider.translate(int, String)` turns a PlayerDB reply (status and body) into a cascade outcome. PlayerDB answers an unknown name with HTTP 400 and `code: "minecraft.invalid_username"`, which must read as a definite miss, not an outage. `UNKNOWN_NAME_BODY` is that reply as captured on 2026-10-25. `lookup`'s HTTP call is not covered.

- **`unknownName400_isDefiniteMiss`**: A 400 carrying `minecraft.invalid_username` is a definite miss.
  - `translate(400, UNKNOWN_NAME_BODY)` is the `ProviderOutcome.notFound()` singleton.
- **`other400_isTransient`**: Any other 400 is a transient miss.
  - `translate(400, …)` is `transientMiss()` for a `minecraft.api_failure` body, a non-JSON body and an empty body.
- **`notFound404_isDefiniteMiss`**: A 404 is a definite miss.
  - `translate(404, "")` is `notFound()`.
- **`serverErrorAndRateLimit_areTransient`**: A 500 (even with the unknown-name body) and a 429 are transient.
  - `translate(500, UNKNOWN_NAME_BODY)` and `translate(429, "")` are `transientMiss()`.
- **`ok200WithPlayer_isHit`**: A 200 with a player is a hit with its UUID and name.
  - `outcome.isHit()` is true; `outcome.hit().uuid()` equals the body's id; `outcome.hit().canonicalName()` equals `"Wenweia"`.
- **`ok200WithSuccessFalse_isDefiniteMiss`**: A 200 whose `success` is false is a definite miss.
  - `outcome.isDefiniteMiss()` is true and `outcome.isHit()` is false.

### `VetsSnapshotProviderTest`

Test: [`VetsSnapshotProviderTest.java`](../src/test/java/org/wynnvets/fetcher/lookup/providers/VetsSnapshotProviderTest.java) · Subject: [`VetsSnapshotProvider`](../src/client/java/org/wynnvets/fetcher/lookup/providers/VetsSnapshotProvider.java)

`VetsSnapshotProvider.translate` turns a `check_membership` snapshot (or none) into a cascade outcome: no snapshot abstains, an unusable `target_uuid` is a transient miss, a good one is a hit carrying the snapshot. `lookup`, which reads the connection state from `V1ApiManager`, and `requestSnapshot`, which sends the frame, are not covered. Snapshots are hand-written JSON parsed through the shared `Json.GSON`.

- **`lookup_sendsOnlyForConfirmedStaffOnALiveSocket`**: The cascade's Vets step sends only for confirmed staff on a connected socket; a non-staff member's verdict is fetched by the gate itself.
  - `sendsLookup(true, true)` is true; `sendsLookup(true, false)`, `sendsLookup(false, true)` and `sendsLookup(false, false)` are false.
- **`translate_null_abstains`**: A null snapshot (a failed or rejected ack) abstains.
  - `translate(null)` is the `ProviderOutcome.abstain()` singleton.
  - `outcome.isAbstain()` is true.
  - `outcome.isDefiniteMiss()` is false.
- **`translate_blankUuid_isTransient`**: A snapshot with a missing or blank `target_uuid` is a transient miss.
  - `translate(...)` is the `ProviderOutcome.transientMiss()` singleton, for `{}` and for `{"target_uuid": "  "}`.
- **`translate_nonUuid_isTransient`**: A `target_uuid` that does not parse is a transient miss.
  - `translate(...)` is the `transientMiss()` singleton, for `{"target_uuid": "not-a-uuid"}`.
- **`translate_validSnapshot_hitCarriesSnapshotAndCanonicalName`**: A good snapshot is a hit with the uuid, the snapshot's username and the snapshot itself.
  - `outcome.isHit()` is true.
  - `outcome.hit().uuid()` equals the parsed `target_uuid`.
  - `outcome.hit().canonicalName()` equals `"Metrafish"`.
  - `outcome.hit().source()` equals `"vets"`.
  - `outcome.hit().vetsSnapshot()` is the same instance as the snapshot passed in.
- **`translate_missingUsername_fallsBackToUuidString`**: Without a `target_username` the canonical name is the uuid text.
  - `outcome.isHit()` is true.
  - `outcome.hit().canonicalName()` equals the `target_uuid` text.

## `org.wynnvets.fetcher.ondemand`

### `CheckReportRendererTest`

Test: [`CheckReportRendererTest.java`](../src/test/java/org/wynnvets/fetcher/ondemand/CheckReportRendererTest.java) · Subject: [`CheckReportRenderer`](../src/client/java/org/wynnvets/fetcher/ondemand/CheckReportRenderer.java)

`CheckReportRenderer` renders the `/wv check` block; the suite pins its pure line builders through `Component.getString()`, so far the Guild line's decision table (`guildLine`) the Discord link line's `(hiatus)` annotation (`discordLinkLine`), both over the payload's guild and a `GuildEvidence` (the Returners roster verdict, the payload guild's roster verdict, the tab-list flag), and the "Last seen" fallback line (`lastSeenFallbackLine`) read from a parsed `last_seen_observed`. The send wrappers and the tab-list, clock and chat reads in `renderCheck` are not covered. Users and snapshots are hand-written JSON parsed through the shared `Json.GSON`; the Returners guild uuid is `VetsApi.GUILD_UUID`.

- **`returnersIn_showsReturnersAndRosterRank`**: A roster that lists the target gives `Returners` and the roster's rank.
  - `guildLine(...).getString()` equals `"Guild: Returners  -  Chief"`, for a payload naming Returners and a Returners roster `IN_ROSTER` with rank `Chief`.
- **`returnersIn_ignoresThePayloadRank`**: The payload's rank is never shown, even when the roster gives none.
  - The line equals `"Guild: Returners"`, for a payload naming Returners with rank `RECRUIT` and a roster `IN_ROSTER` with a null rank.
- **`returnersAbsent_payloadSaysReturners_showsCatchingUp`**: A roster that answered "not a member" overrides the payload.
  - The line equals `"Guild: guildless  -  Wynncraft profile still catching up"`, for a payload naming Returners and a roster `NOT_IN_ROSTER`.
- **`returnersUnknown_payloadSaysReturners_showsCachedTail_noRank`**: A failed Returners roster call leaves the payload's guild with a yellow `(cached)` tail and no rank.
  - The line equals `"Guild: Returners  (cached)"`, for a payload naming Returners and a roster `UNKNOWN`.
  - The last sibling's text equals `"  (cached)"`.
  - That sibling's colour equals yellow.
- **`tabListOnly_showsReturners`**: The tab list alone confirms Returners, over a payload naming another guild and a failed roster.
  - The line equals `"Guild: Returners"`, for a payload naming `Other Guild`, a roster `UNKNOWN` and the tab-list flag set.
- **`otherGuildIn_withRank`**: A payload guild whose roster lists the target shows name, prefix and the roster's rank.
  - The line equals `"Guild: Other Guild  [OTH]  -  Captain"`, for a payload naming `Other Guild` (rank `RECRUIT`) and an other-guild roster `IN_ROSTER` with rank `Captain`.
- **`otherGuildIn_rankUnreadable_showsGuildNoRank`**: A listed target with no readable rank shows the guild with no rank, not the payload's.
  - The line equals `"Guild: Other Guild  [OTH]"`, for an other-guild roster `IN_ROSTER` with a null rank.
  - The line does not contain `"RECRUIT"`.
- **`otherGuildAbsent_showsCatchingUp`**: An other-guild roster that answered "not a member" gives the catching-up line.
  - The line equals `"Guild: guildless  -  Wynncraft profile still catching up"`, for an other-guild roster `NOT_IN_ROSTER`.
- **`otherGuildUnknown_showsCachedTail_noRank`**: A failed other-guild roster call leaves the payload's guild and prefix with the `(cached)` tail, no rank.
  - The line equals `"Guild: Other Guild  [OTH]  (cached)"`, for an other-guild roster `UNKNOWN`.
  - The line does not contain `"RECRUIT"`.
- **`guildlessPayload_isGuildlessWhateverTheRoster`**: A payload naming no guild reads `guildless` whatever the roster verdicts.
  - The line equals `"Guild: guildless"`, for a Returners roster `NOT_IN_ROSTER`.
  - The line equals `"Guild: guildless"`, for a Returners roster `UNKNOWN`.
- **`guildlessPayload_discordTierAnnotationUnchanged`**: A guildless payload with a `member`-tier Discord snapshot keeps the cached roster annotation.
  - The line equals `"Guild: guildless  -  appears in vets roster (cached)"`.
- **`noProfile_showsNoWynncraftProfile`**: No Wynncraft profile reads as such.
  - `guildLine(null, ...)` equals `"Guild: (no Wynncraft profile)"`.
- **`evidence_nullReturners_readsAsUnknown`**: A null Returners result reads as `UNKNOWN` and confirms nothing, but the tab list still can.
  - `evidence.returners().verdict()` equals `UNKNOWN`, where `evidence` = `new GuildEvidence(null, null, false)`.
  - `evidence.confirmsReturners()` is false.
  - `new GuildEvidence(null, null, true).confirmsReturners()` is true.
- **`hiatus_guildlessOnline_noStaleHint`**: A hiatus role on a guildless target gets no stale hint, even when the payload says they are online.
  - `discordLinkLine(...).getString()` equals `"Discord link: @meta  (42)  -  registered  (hiatus)"`, for a hiatus snapshot, a payload with `online` true and no guild, and evidence of a Returners roster `NOT_IN_ROSTER` with no other-guild roster and no tab-list hit.
- **`hiatus_rosterConfirmsReturners_showsNowInReturnersStale`**: A Returners roster that lists the target puts them back in Returners, so the hiatus role may be stale.
  - The line equals `"Discord link: @meta  (42)  -  registered  (hiatus - now in Returners; role may be stale)"`, for a Returners roster `IN_ROSTER`.
- **`hiatus_tabListConfirmsReturners_showsStale`**: The tab list alone gives the same hint.
  - The line equals the same text, for a Returners roster `UNKNOWN` and the tab-list flag set, over a payload naming `Other Guild`.
- **`hiatus_otherGuildRosterIn_showsNowInGuildStale`**: The payload guild's own roster listing the target names that guild.
  - The line equals `"Discord link: @meta  (42)  -  registered  (hiatus - now in Other Guild; role may be stale)"`, for an other-guild roster `IN_ROSTER`.
- **`hiatus_rosterUnknown_noHint`**: A roster that did not answer gives no hint.
  - The line equals `"Discord link: @meta  (42)  -  registered  (hiatus)"`, for a Returners roster `UNKNOWN` over a payload naming Returners.
  - The line equals the same text, for an other-guild roster `UNKNOWN`.
- **`notHiatus_neverShowsHint`**: A `member` tier gets no annotation whatever the evidence.
  - The line equals `"Discord link: @meta  (42)  -  member"`, for a Returners roster `IN_ROSTER` and the tab-list flag set.
- **`discordLine_snapshotUnavailableOrNotLinked`**: A missing or empty snapshot reads as unavailable, and an unlinked one as not linked.
  - The line equals `"Discord link: (snapshot unavailable)"` for a null snapshot.
  - The line equals `"Discord link: (snapshot unavailable)"` for a snapshot with no `discord`.
  - The line equals `"Discord link: not linked"` for `{"linked": false}`.
- **`lastSeenFallback_withObservation_isLabelledBestGuessOnly`**: An observation five minutes old reads as an age with the bare `(best guess)` label, naming no server and no server change.
  - The line, for a snapshot parsed from `last_seen_observed` with `ts` five minutes ago and `server_at_observation` `NA35`, starts with `"Last seen on Wynncraft: "`.
  - The line ends with `" ago  (best guess)"`.
  - The line does not contain `"NA35"`.
  - The line does not contain `"server-change"`.
- **`lastSeenFallback_withoutServer_isTheSameLabel`**: A null `server_at_observation` gives the same label.
  - The line ends with `"  (best guess)"`, for an observation five minutes ago with a null server.
- **`lastSeenFallback_tsZero_isHidden`**: A `ts` of 0 reads as no observation.
  - The line equals `"Last seen on Wynncraft: (hidden)"`, for `ts` 0 with server `NA35`.
- **`lastSeenFallback_noObservation_isHidden`**: A null snapshot, or one without `last_seen_observed` (an older server), is hidden.
  - The line equals `"Last seen on Wynncraft: (hidden)"` for a null snapshot.
  - The line equals the same text for a snapshot parsed from `{}`.
- **`lastSeenFallback_selfAndTabList_readNow`**: Self and a tab-list hit read as now, ahead of any observation.
  - The line equals `"Last seen on Wynncraft: now  (self)"`, for self with tab-list server `WC7`.
  - The line equals `"Last seen on Wynncraft: now  (tab-list: WC7)"`, for a non-self target with tab-list server `WC7`.

### `LeaderboardFetcherTest`

Test: [`LeaderboardFetcherTest.java`](../src/test/java/org/wynnvets/fetcher/ondemand/LeaderboardFetcherTest.java) · Subject: [`LeaderboardFetcher`](../src/client/java/org/wynnvets/fetcher/ondemand/LeaderboardFetcher.java)

`LeaderboardFetcher` fetches the server's all-time ranking for `/wv list xp` or `/wv list graids` and prints it the way `/gu list` prints guild XP. The suite pins `parse`, which takes a row's rank from its position in `entries` and reads `value` as a `long`, and `format`: the heading, the row text and colours, the `SHOWN` cut-off, the empty list and the metrics it refuses. The request is not covered. Bodies are built by two helpers, `body(entries)` and `row(username, value)`, which splice raw JSON, so a test can pass a JSON null, an empty string or a string-typed value. `lines(page)` splits a page's `getString()` on newlines, and `assertColour` compares a component's style colour to a `ChatFormatting`'s.

- **`aRowKeepsItsPositionAsItsRankAndAValuePast2To31`**: Two rows parse in order, ranked 1 and 2, with a value too large for an `int`.
  - `parse` of `Crasher` 48618507581 then `Holidaze` 7 equals `[Entry(1, "Crasher", 48618507581L), Entry(2, "Holidaze", 7L)]`.
- **`aRowWithNoNameOrNoNumericValueIsSkippedAndLeavesAGapInTheRanks`**: Rows with an empty name, a JSON-null name, a string value or no object are skipped, and the rows after them keep their positions.
  - `parse` of six entries (`First` 9, an empty name, a null name, `Text` with the string `"6"`, the array `[]`, `Sixth` 5) equals `[Entry(1, "First", 9L), Entry(6, "Sixth", 5L)]`.
- **`aBodyThatIsNotJsonOrNotAnObjectOrHasNoEntriesArrayIsNull`**: A body that is not JSON (a proxy's error page, a truncated body), or has no `entries` array, is unreadable rather than a thrown parse error.
  - `parse("<html>502 Bad Gateway</html>")`, `parse("{\"entries\":[")`, `parse("[]")`, `parse("{}")` and `parse("{\"entries\":{}}")` are each null.
- **`xpRowsReadLikeGuList`**: An XP page is a heading, then one `#rank name - value XP` line per row.
  - `lines(format(XP, [Entry(1, "Crasher", 48618507581L), Entry(2, "Holidaze", 1L)]))` equals `["All-time Guild XP", "#1 Crasher - 48618507581 XP", "#2 Holidaze - 1 XP"]`.
- **`graidRowsSayRaidsAndOneRaidIsSingular`**: A graids page says `Guild Raids`, and `Guild Raid` for a value of 1.
  - `lines(format(GRAIDS, [Entry(1, "A", 2137L), Entry(2, "B", 1L)]))` equals `["All-time Guild Raids", "#1 A - 2137 Guild Raids", "#2 B - 1 Guild Raid"]`.
- **`theHeadingIsBoldGoldAndARowIsColouredLikeGuListWithoutTheBold`**: The heading is a bold gold sibling, and a row's four siblings are gold, white, dark gray and gray, under a root that is not bold.
  - `format(XP, [Entry(1, "Crasher", 5L)]).getSiblings()` has size 5.
  - Sibling 0's colour is GOLD, and it is bold.
  - Siblings 1 to 4 have the colours GOLD, WHITE, DARK_GRAY and GRAY.
  - The root's style is not bold (so the rows do not inherit the heading's bold).
- **`onlyTheRowsRankedUpToTheCutOffArePrinted`**: Of 30 rows, only the first 25 are printed.
  - `LeaderboardFetcher.SHOWN` equals 25, as many rows as `/gu list` prints.
  - `lines(format(XP, entries))`, for rows ranked 1 to 30, has size 26 (the heading plus 25 rows).
  - Its last line equals `"#25 P25 - 75 XP"`.
- **`noRowsIsAYellowLine`**: An empty list is one yellow line.
  - `format(GRAIDS, [])`'s `getString()` equals `"No all-time Guild Raids recorded yet."`.
  - Its colour is YELLOW.
- **`aMetricTheServerDoesNotRankIsRefused`**: `format` throws for the two metrics with no leaderboard.
  - `format(STREAK, [])` and `format(RETURN, [])` each throw `IllegalArgumentException`.

### `OnlineMemberServiceTest`

Test: [`OnlineMemberServiceTest.java`](../src/test/java/org/wynnvets/fetcher/ondemand/OnlineMemberServiceTest.java) · Subject: [`OnlineMemberService`](../src/client/java/org/wynnvets/fetcher/ondemand/OnlineMemberService.java)

`OnlineMemberService.merge` combines the tab list, the connected-user list and the Wynntils guild data; the suite pins `overlayRoster`, the step that lays the server's polled roster (UUID to current username) over the Wynntils-derived maps, whose keys are dashed lowercase `UUID.toString()` text, `trustedTabEntries`, the gate that reads the tab list's guild column only for a Returners member, `supplementConnected`, which adds the server's connected vetsmod users to the name maps (every tier gets a display name, only guild tier can be resolved from a tab name), and `graceCandidates`, which picks the names the grace cache may remember (guild tier only). The rest of `merge` reads Wynntils models and the tab list and is not covered. Each map test starts from two empty maps and, where it says Wynntils knows a player, seeds both with `OldName` under the dashed lowercase uuid `DASHED`.

- **`overlayRoster_sameSpelling_replacesWynntilsName`**: A roster key spelled like the Wynntils key replaces the name.
  - `uuidToUsername` equals `{DASHED: "NewName"}` after `overlayRoster` with roster `{DASHED: "NewName"}`.
  - `usernameToUuid.get("newname")` equals `DASHED`.
- **`overlayRoster_undashedUppercaseKey_replacesInsteadOfAdding`**: The same player's roster key spelled undashed and upper case still replaces the entry, rather than adding a second one.
  - `uuidToUsername` equals `{DASHED: "NewName"}` after `overlayRoster` with roster `{UNDASHED_UPPER: "NewName"}`.
  - `usernameToUuid.get("newname")` equals `DASHED` (the canonical key, not the roster's spelling).
- **`overlayRoster_unparseableKey_keptRaw`**: A key that is not a UUID is kept as it is.
  - `uuidToUsername` equals `{"not-a-uuid": "Somebody"}` after `overlayRoster` with roster `{"not-a-uuid": "Somebody"}` on empty maps.
  - `usernameToUuid.get("somebody")` equals `"not-a-uuid"`.
- **`overlayRoster_nullOrBlankValue_skipped`**: Roster entries with a null or blank name change nothing.
  - `uuidToUsername` equals `{DASHED: "OldName"}` after `overlayRoster` with a roster holding a null name for `DASHED` and a blank name for another uuid.
  - `usernameToUuid` has size 1.
- **`overlayRoster_emptyRoster_noChange`**: An empty roster leaves both maps as they were.
  - `uuidToUsername` equals `{DASHED: "OldName"}`.
  - `usernameToUuid` equals `{"oldname": DASHED}`.
- **`trustedTabEntries_notReturners_emptyAndNeverParsed`**: A player who is not a Returners member gets no tab entries, and the tab list is not even parsed, because its guild column is their own guild's, not Returners'.
  - The supplier is never called: its body is a `fail(...)` that would fail the test.
  - The returned list equals `List.of()` for `returners` false.
- **`trustedTabEntries_returners_passesParsedListThrough`**: A Returners member gets the parsed entries unchanged.
  - The returned list equals `["Alpha", "Bravo"]` for `returners` true and a supplier returning those two names.
- **`supplementConnected_guildUser_resolvableByNameAndDisplayed`**: A connected guild-tier user is both displayed and resolvable by name.
  - `uuidToUsername` equals `{"g-uuid": "GuildVet"}` after `supplementConnected` with that one guild-tier user.
  - `usernameToUuid` equals `{"guildvet": "g-uuid"}`.
- **`supplementConnected_honouraryAndWaitlist_displayedButNotResolvableByName`**: A connected honourary or waitlist user gets a display name but cannot be resolved from a tab name.
  - `uuidToUsername` equals `{"h-uuid": "Honour", "w-uuid": "Waiter"}` after `supplementConnected` with one honourary and one waitlist user.
  - `usernameToUuid` equals `{}`.
- **`supplementConnected_alreadyKnown_keepsExistingEntries`**: A uuid the maps already know keeps its name.
  - `uuidToUsername` equals `{DASHED: "RosterName"}` after `supplementConnected` with a guild-tier user of that uuid named `ClientName`.
  - `usernameToUuid` equals `{"rostername": DASHED, "clientname": DASHED}`: the client's own name also resolves, to the same uuid.
- **`graceCandidates_onlyGuildTier_withOrWithoutUuid`**: Only guild-tier players are candidates, whether or not they carry a UUID.
  - The result equals `{"WithUuid", "TabOnly"}` for a list of two guild-tier players (one with a uuid, one tab-only with `""`), one honourary and one waitlist player.
- **`graceCandidates_noPlayers_empty`**: No players give no candidates.
  - The result equals the empty set for `List.of()`.
- **`graceReadds_aReturnersViewerGetsTheOfflineNamesBack`**: For a Returners viewer, the grace names not online now are listed again.
  - `graceReadds(true, ["Gone", "Here"], {"Here"})` equals `["Gone"]`.
- **`graceReadds_aViewerOutsideReturnersGetsNone`**: For a viewer outside Returners nothing comes back, so a name remembered while the viewer was wrongly taken for a member stays out.
  - `graceReadds(false, ["Gone"], {})` is empty.

### `ReturnersRosterProbeTest`

Test: [`ReturnersRosterProbeTest.java`](../src/test/java/org/wynnvets/fetcher/ondemand/ReturnersRosterProbeTest.java) · Subject: [`ReturnersRosterProbe`](../src/client/java/org/wynnvets/fetcher/ondemand/ReturnersRosterProbe.java)

`ReturnersRosterProbe` checks whether a UUID is in a guild's wapi roster, and returns membership plus a best-effort rank and legacy name. The suite pins `analyzeRoster`: membership comes from a shape-agnostic walk of the whole payload, while rank (capitalised) and legacy name come only from the `members.<rank>.<name>` shape. It also pins `membershipFromResponse`, the pure step both HTTP methods share after the call: a status other than 200, or a body that is not a JSON object, is `UNKNOWN`, never absence. The HTTP calls themselves are not covered. Payloads are hand-written JSON parsed through the shared `Json.GSON`, some deliberately departing from wapi's real shape.

- **`member_rankIsCapitalisedAndLegacyNameRead`**: A member under `owner` with a `legacyName` is in the guild, with rank `Owner` and that legacy name.
  - `m.inGuild()` is true, where `m` = `analyzeRoster` of a payload with `members.owner` holding `Metrafish` (uuid `METRAFISH`, `legacyName` `OldMetrafish`) and `members.chief` holding `Holidaze`, looked up with `METRAFISH_KEY` (undashed Metrafish uuid).
  - `m.rank()` equals `"Owner"` (the bucket `owner`, capitalised).
  - `m.legacyName()` equals `"OldMetrafish"`.
- **`member_withoutLegacyName`**: A member under `chief` with no `legacyName` has rank `Chief` and a null legacy name.
  - `m.inGuild()` is true, where `m` = `analyzeRoster` of a payload with `members.chief.Metrafish` (uuid `METRAFISH`, no `legacyName`), looked up with `METRAFISH_KEY`.
  - `m.rank()` equals `"Chief"`.
  - `m.legacyName()` is null.
- **`member_withNullLegacyName`**: A JSON-null `legacyName` reads as none (null) and the rank is still `Chief`.
  - `m.inGuild()` is true, where `m` = `analyzeRoster` of a payload with `members.chief.Metrafish` (uuid `METRAFISH`, `"legacyName": null`), looked up with `METRAFISH_KEY`.
  - `m.rank()` equals `"Chief"`.
  - `m.legacyName()` is null.
- **`absent_isNotInGuild`**: A UUID that is not in the payload gives not-in-guild with null rank and legacy name.
  - `m.inGuild()` is false, where `m` = `analyzeRoster` of a payload listing only `Holidaze` under `members.chief`, looked up with `METRAFISH_KEY`.
  - `m.rank()` is null.
  - `m.legacyName()` is null.
- **`membershipComesFromTheWholePayload_rankOnlyFromTheMembersShape`**: A UUID appearing only as a key outside `members` counts as in the guild, with null rank and legacy name.
  - `m.inGuild()` is true, where `m` = `analyzeRoster` of `{"elsewhere": {METRAFISH: 1}}` (Metrafish's uuid as a key outside `members`), looked up with `METRAFISH_KEY`.
  - `m.rank()` is null.
  - `m.legacyName()` is null.
- **`anObjectValuedTotalBucketIsSkipped`**: An object-valued `total` bucket holding the member is skipped by name, so rank is `Recruit` and legacy name comes from the `recruit` bucket.
  - `m.rank()` equals `"Recruit"`, where `m` = `analyzeRoster` of a payload with an object-valued `members.total` (Metrafish, `legacyName` `FromTotal`) and `members.recruit` (Metrafish, `legacyName` `FromRecruit`), looked up with `METRAFISH_KEY`; the `total` bucket is skipped.
  - `m.legacyName()` equals `"FromRecruit"` (the `recruit` entry, not the skipped `total` one).
- **`nonObjectMembersAreSkipped_andUpperCaseDashedMatchesUndashed`**: A non-object `Broken` entry is skipped, and an uppercase dashed UUID in the payload matches the undashed lowercase key, giving rank `Owner`.
  - `m.inGuild()` is true, where `m` = `analyzeRoster` of a payload with `members.owner` holding `"Broken": 5` (a non-object, skipped) and Metrafish under the upper-cased dashed uuid `METRAFISH.toUpperCase(Locale.ROOT)`, looked up with the undashed lower-case `METRAFISH_KEY`.
  - `m.rank()` equals `"Owner"`.
- **`nullPayload_isNotInGuild`**: A null payload gives not-in-guild.
  - `ReturnersRosterProbe.analyzeRoster(null, METRAFISH_KEY).inGuild()` is false.

- **`membershipFromResponse_non200_isUnknown`**: A failed status is `UNKNOWN`, whatever the body says.
  - `m.verdict()` equals `RosterVerdict.UNKNOWN` for each of status 404, 429 and 500, where `m` = `membershipFromResponse(status, body, METRAFISH_KEY)` and `body` is a roster that lists Metrafish under `members.chief`.
  - `m.inGuild()` is false for each.
  - `m.rank()` is null for each.
- **`membershipFromResponse_unparseableBody_isUnknown`**: A 200 whose body is not JSON is `UNKNOWN`.
  - `membershipFromResponse(200, "<html>", METRAFISH_KEY).verdict()` equals `UNKNOWN`.
- **`membershipFromResponse_emptyBody_isUnknown`**: A 200 with an empty body (Gson reads it as a null payload) is `UNKNOWN`.
  - `membershipFromResponse(200, "", METRAFISH_KEY).verdict()` equals `UNKNOWN`.
- **`membershipFromResponse_nonObjectPayload_isUnknown`**: A 200 whose JSON is an array is `UNKNOWN`.
  - `membershipFromResponse(200, "[1, 2]", METRAFISH_KEY).verdict()` equals `UNKNOWN`.
- **`membershipFromResponse_absent_isNotInRoster`**: A 200 roster that does not list the UUID is `NOT_IN_ROSTER`.
  - `membershipFromResponse(200, json, METRAFISH_KEY).verdict()` equals `NOT_IN_ROSTER`, where `json` lists only `Holidaze` under `members.chief`.
- **`membershipFromResponse_present_isInRosterWithRank`**: A 200 roster that lists the UUID is `IN_ROSTER` with its rank.
  - `m.verdict()` equals `IN_ROSTER`, where `m` = `membershipFromResponse(200, ROSTER_WITH_METRAFISH, METRAFISH_KEY)`.
  - `m.rank()` equals `"Chief"`.
- **`membershipFromResponse_presentButRankless_isInRosterWithNullRank`**: A UUID found outside `members.<rank>` is `IN_ROSTER` with a null rank.
  - `m.verdict()` equals `IN_ROSTER`, where `m` = `membershipFromResponse(200, {"elsewhere": {METRAFISH: 1}}, METRAFISH_KEY)`.
  - `m.rank()` is null.
- **`unknown_isNotInGuild_butDistinguishableFromAbsence`**: `unknown()` is not a member but is a different verdict from `notInGuild()`.
  - `ReturnersMembership.unknown().inGuild()` is false.
  - `ReturnersMembership.notInGuild().verdict()` is not equal to `ReturnersMembership.unknown().verdict()`.

### `TimeLabelsTest`

Test: [`TimeLabelsTest.java`](../src/test/java/org/wynnvets/fetcher/ondemand/TimeLabelsTest.java) · Subject: [`TimeLabels`](../src/client/java/org/wynnvets/fetcher/ondemand/TimeLabels.java)

`TimeLabels` formats relative dates and ages: a day-level date label, a coarse years/months/days label, and a seconds-based age. The suite pins `humanizeAge` at each unit boundary, and the two date labels in both their forms. The overloads that take a `LocalDate` and an explicit `today`, and `toLocalDate(Instant, ZoneId)`, read no clock and carry the label tables: they are pinned with the fixed zone `BUENOS_AIRES` (America/Argentina/Buenos_Aires, UTC-3 all year) and a fixed `today`, including the evening on which the UTC date is a day ahead of the local one. The String overloads parse the text and pass `LocalDate.now()` to those, so each has one assertion, through the `assertLabel` helper, on an input that cannot straddle a unit boundary on any calendar day: the helper reads the date before and after the call and skips the assertion with `assumeTrue` if midnight passed in between. Inputs are date strings derived from the same default-zone date.

Asserting helpers:

- **`assertLabel`**: Given `want`, a date-shifting function `from` and a label function `label`: reads `before` = `LocalDate.now()`, computes `got` = `label` applied to `from(before).toString()`, then skips the test unless `LocalDate.now()` still equals `before` (no midnight crossing), then asserts `got` equals `want`.

Tests:

- **`humanizeAge_unitBoundaries`**: Seconds map to 0s, 59s, 1m, 59m, 1h, 23h, 1d, 29d, then 30 days gives "1 month", 60 days "2 months", 365 days minus a second "12 months", 365 days "1 year", 730 days "2 years".
  - `TimeLabels.humanizeAge(s)` equals the expected string, for each `s` in seconds (`DAY` = 86400): 0 -> `"0s"`; 59 -> `"59s"`; 60 -> `"1m"`; 3599 -> `"59m"`; 3600 -> `"1h"`; `DAY - 1` -> `"23h"`; `DAY` -> `"1d"`; `DAY * 30 - 1` -> `"29d"`; `DAY * 30` -> `"1 month"`; `DAY * 60` -> `"2 months"`; `DAY * 365 - 1` -> `"12 months"`; `DAY * 365` -> `"1 year"`; `DAY * 730` -> `"2 years"`.
- **`humanizeAge_negativeReadsAsZero`**: An age of -5 seconds reads as `0s`.
  - `TimeLabels.humanizeAge(-5)` equals `"0s"`.
- **`toRelativeDateLabel_ofText_comparesWithTodayOnTheClock`**: The date string of 3 days before today on the clock reads "3 days ago".
  - `assertLabel("3 days ago", d -> d.minusDays(3), TimeLabels::toRelativeDateLabel)`: the label of today's date minus 3 days, as text, equals `"3 days ago"`.
- **`toCoarseRelativeDateLabel_ofText_comparesWithTodayOnTheClock`**: The date string of 11 years before today on the clock reads "11 years ago".
  - `assertLabel("11 years ago", d -> d.minusYears(11), TimeLabels::toCoarseRelativeDateLabel)`: the coarse label of today's date minus 11 years, as text, equals `"11 years ago"`.
- **`toLocalDate_cutsTheInstantAtTheGivenZone`**: An instant is cut to the calendar date in the given zone, and local midnight in UTC-3 is the boundary.
  - `TimeLabels.toLocalDate(Instant.parse("2026-10-22T01:07:00Z"), zone)` equals 2026-10-22 for `UTC` and 2026-10-21 for `BUENOS_AIRES`.
  - For `BUENOS_AIRES`: `2026-10-22T02:59:59Z` gives 2026-10-21 and `2026-10-22T03:00:00Z` gives 2026-10-22.
- **`toRelativeDateLabel_explicitToday`**: With a fixed today of 2026-10-21, the same day, yesterday and 3 days back give "today", "yesterday", "3 days ago"; tomorrow and 3 days ahead give "tomorrow" and "in 3 days".
  - `TimeLabels.toRelativeDateLabel(date, today)` equals the expected text: `today` -> `"today"`; minus 1 day -> `"yesterday"`; minus 3 days -> `"3 days ago"`; plus 1 day -> `"tomorrow"`; plus 3 days -> `"in 3 days"`.
- **`toRelativeDateLabel_lateEveningJoinReadsToday`**: The in-game case. A join at `2026-10-22T01:07:00Z`, cut to the `BUENOS_AIRES` date and checked on local 2026-10-21, reads "today", and "yesterday" on the next local day.
  - `toRelativeDateLabel(toLocalDate(join, BUENOS_AIRES), 2026-10-21)` equals `"today"`.
  - The same date against 2026-10-22 equals `"yesterday"`.
- **`toCoarseRelativeDateLabel_explicitTodayYearsMonthsThenDays`**: With a fixed today of 2026-10-13, 1 and 11 years back give "1 year ago" and "11 years ago", 1 and 5 months give "1 month ago" and "5 months ago", 27 days gives "27 days ago", and today gives "today".
  - `TimeLabels.toCoarseRelativeDateLabel(date, today)` equals the expected text: minus 1 year -> `"1 year ago"`; minus 11 years -> `"11 years ago"`; minus 1 month -> `"1 month ago"`; minus 5 months -> `"5 months ago"`; minus 27 days -> `"27 days ago"`; the same day -> `"today"`.
- **`toCoarseRelativeDateLabel_localAnniversaryReadsTheFullYear`**: A first join at 22:00 UTC-3 on 13 October 2015 (`2015-10-14T01:00:00Z`), checked on 2026-10-13, reads 11 years at its local date and 10 years at its UTC date.
  - `toCoarseRelativeDateLabel(toLocalDate(firstJoin, BUENOS_AIRES), 2026-10-13)` equals `"11 years ago"`.
  - `toCoarseRelativeDateLabel(toLocalDate(firstJoin, UTC), 2026-10-13)` equals `"10 years ago"`.
- **`dateLabels_returnUnparseableTextAsIs`**: Both date-label methods return `not-a-date` unchanged.
  - `TimeLabels.toRelativeDateLabel("not-a-date")` equals `"not-a-date"`.
  - `TimeLabels.toCoarseRelativeDateLabel("not-a-date")` equals `"not-a-date"`.

## `org.wynnvets.fetcher.polling`

### `LaurelPollerTest`

Test: [`LaurelPollerTest.java`](../src/test/java/org/wynnvets/fetcher/polling/LaurelPollerTest.java) · Subject: [`LaurelPoller`](../src/client/java/org/wynnvets/fetcher/polling/LaurelPoller.java)

`LaurelPoller.parse` turns the server's `/v1/outbound/laurels` body into an immutable `LaurelStandings`, and the body is untrusted input to a render-thread lookup. The suite pins that a bad entry costs only itself (each skip rule), the first-wins rule for a repeated player and metric, the column order of a player's laurels, the reading of `collect`, and that a body of the wrong shape gives `null` so `PolledJson` keeps its snapshot. Only the package-private `parse(String)` is exercised, so there is no network. The tests use two fixed players, `ALICE` (`11111111-2222-3333-4444-555555555555`) and `BOB` (`66666666-7777-8888-9999-000000000000`); `entry(uuid, metric, place)` builds one laurel object and `body(entries…)` wraps them in `{"laurels":[…]}`.

- **`aResponseBecomesAPerPlayerLookup`**: A full response yields each player's laurels, and an empty `collect` is empty.
  - `standings.byPlayer().size()` equals 2, for a body holding `ALICE` xp 1, `ALICE` return 3, `BOB` graids 2, plus `updated_at`, `sources` and an empty `collect`.
  - `standings.byPlayer().get(ALICE)` equals `List.of(new Laurel(XP, 1), new Laurel(RETURN, 3))`.
  - `standings.byPlayer().get(BOB)` equals `List.of(new Laurel(GRAIDS, 2))`.
  - `standings.collect()` is empty.
- **`anEmptyLaurelsArrayIsAnEmptyGenerationNotNull`**: `{"laurels":[]}` is a real generation, not the `null` that means "not fetched yet".
  - `standings` is not null, where `standings` is `parse(body())`.
  - `standings.byPlayer()` is empty.
- **`dashedAndUndashedUuidsAreTheSamePlayer`**: A dashed and a 32-character uuid for the same player land in one entry.
  - `standings.byPlayer().size()` equals 1, for `ALICE` xp 1 in dashed form and `ALICE` graids 2 as `11111111222233334444555555555555`.
  - `standings.byPlayer().get(ALICE).size()` equals 2.
- **`anEntryThatIsNotAnObjectIsSkippedAndTheRestKept`**: Non-object array elements are skipped and the object after them is kept.
  - `standings.byPlayer().get(ALICE)` equals `List.of(new Laurel(XP, 1))`, for the array `["xp", 7, null, [], <ALICE xp 1>]`.
- **`anUnparseableUuidIsSkipped`**: An entry whose uuid is not a uuid, or is missing, is skipped.
  - `standings.byPlayer().keySet()` equals `Set.of(ALICE)`, for entries with uuid `"not-a-uuid"`, no uuid, and `ALICE` graids 1.
- **`anUnknownOrMissingMetricIsSkipped`**: An unknown metric name, a differently cased one and a missing one are all skipped.
  - `standings.byPlayer().keySet()` equals `Set.of(BOB)`, for `ALICE` with metrics `"kills"`, `"XP"` and none, and `BOB` xp 1.
- **`aPlaceOutsideOneToThreeIsSkipped`**: Places 0, 4 and -1, and a missing place, are skipped.
  - `standings.byPlayer().keySet()` equals `Set.of(BOB)`, for `ALICE` xp 0, graids 4, streak -1 and return with no place, and `BOB` xp 3.
- **`theFirstOfARepeatedPlayerAndMetricWins`**: A second entry for the same player and metric is ignored.
  - `standings.byPlayer().get(ALICE)` equals `List.of(new Laurel(XP, 2))`, for `ALICE` xp 2 followed by `ALICE` xp 1.
- **`aPlayersLaurelsAreOrderedBySheetColumn`**: A player's laurels come out in column order whatever order the server listed them.
  - `standings.byPlayer().get(ALICE)` equals `Laurel(XP, 3), Laurel(GRAIDS, 1), Laurel(STREAK, 2), Laurel(RETURN, 1)`, for entries listed return, streak, xp, graids.
- **`collectNamesAreReadAndUnknownOnesDropped`**: `collect` keeps the names this client knows, once each, and drops the rest.
  - `standings.collect()` equals `Set.of(STREAK)`, for `"collect":["streak","kills",7,null,{},"streak"]`.
- **`aMissingOrNonArrayCollectIsEmpty`**: No `collect`, a string `collect` and a null `collect` all give an empty set.
  - `parse("{\"laurels\":[]}").collect()` is empty.
  - `parse("{\"laurels\":[],\"collect\":\"streak\"}").collect()` is empty.
  - `parse("{\"laurels\":[],\"collect\":null}").collect()` is empty.
- **`aBodyThatIsNotTheExpectedShapeIsNull`**: A body that is not an object with a `laurels` array gives `null`.
  - `parse(body)` is null for `""`, `"null"`, `"[]"`, `"\"laurels\""`, `"{}"`, `{"laurels":{}}` and `{"laurels":null,"collect":["streak"]}`.
- **`malformedJsonThrowsForPolledJsonToCatch`**: Malformed JSON throws, which `PolledJson` catches and treats as a kept snapshot.
  - `parse("{\"laurels\":[")` throws `JsonSyntaxException`.
- **`theResultCannotBeMutatedThroughItsAccessors`**: The published value is deeply immutable.
  - Adding a `Laurel` to `standings.byPlayer().get(ALICE)` throws `UnsupportedOperationException`.
  - `standings.byPlayer().clear()` throws `UnsupportedOperationException`.
  - `standings.collect().add(XP)` throws `UnsupportedOperationException`.

### `PolledJsonMapTest`

Test: [`PolledJsonMapTest.java`](../src/test/java/org/wynnvets/fetcher/polling/PolledJsonMapTest.java) · Subject: [`PolledJsonMap`](../src/client/java/org/wynnvets/fetcher/polling/PolledJsonMap.java)

`PolledJsonMap` is a flat string-to-string JSON map fetched from the VetsMod server on a schedule and published as an immutable snapshot, with two production instances: `WYNN_ALIASES` (keys case-folded) and `GUILD_ROSTER` (keys left as-is). The suite pins that the key normalizer applies at both ingest and lookup, the cold-cache contract (empty snapshot, null get), snapshot stability across polls, and parse-failure and value-filtering behaviour. Only `parse(String)` is exercised, with no network. The tests use the real production constants and reset both to empty after each case, plus one fresh instance for the cold case.

- **`aliasKeysAreFoldedOnBothSides`**: After parsing key `OldNamE`, the alias map resolves it under `OldNamE`, `oldname` and `OLDNAME`.
  - `PolledJsonMap.WYNN_ALIASES.get(k)` equals `"uuid-1"` for `k` = `"OldNamE"`, `"oldname"`, `"OLDNAME"`, after `WYNN_ALIASES.parse("{\"OldNamE\": \"uuid-1\"}")`.
- **`aliasKeysAreStoredFolded`**: The alias snapshot is exactly `{oldname: uuid-1}`, proving ingest folded the key.
  - `PolledJsonMap.WYNN_ALIASES.snapshot()` equals `Map.of("oldname", "uuid-1")` after parsing `{"OldNamE": "uuid-1"}` (the key is stored lower-cased).
- **`rosterKeysAreNotFolded`**: The roster keeps `A1B2-C3D4` in its snapshot, resolves it to `Metrafish` by exact key, and returns null for the lowercase spelling.
  - `PolledJsonMap.GUILD_ROSTER.snapshot()` equals `Map.of("A1B2-C3D4", "Metrafish")` after parsing `{"A1B2-C3D4": "Metrafish"}`.
  - `PolledJsonMap.GUILD_ROSTER.get("A1B2-C3D4")` equals `"Metrafish"`.
  - `PolledJsonMap.GUILD_ROSTER.get("a1b2-c3d4")` is null.
- **`aColdInstanceIsAnEmptyMapAndANullGet`**: A freshly constructed, never-parsed instance has an empty snapshot and returns null from `get`.
  - `cold.snapshot()` is empty, where `cold` is a new `PolledJsonMap` that has never been parsed.
  - `cold.get("anything")` is null.
- **`anEmptyPayloadPublishesAnEmptyMap`**: Parsing `{}` after a populated payload replaces the roster with an empty map and `get("uuid-1")` becomes null.
  - `PolledJsonMap.GUILD_ROSTER.snapshot()` is empty after parsing `{"uuid-1": "Metrafish"}` and then `{}`.
  - `PolledJsonMap.GUILD_ROSTER.get("uuid-1")` is null after that pair of parses.
- **`snapshotHandsBackOneStableReference`**: Two snapshots between polls are the same instance; a held snapshot is unchanged after the next parse, which publishes a new map.
  - `first` (the first `GUILD_ROSTER.snapshot()` read, after parsing `{"uuid-1": "Metrafish"}`) is the same instance as a second `snapshot()` read with no parse in between.
  - `first` still equals `Map.of("uuid-1", "Metrafish")` after the next parse of `{"uuid-2": "Holidaze"}`.
  - `GUILD_ROSTER.snapshot()` equals `Map.of("uuid-2", "Holidaze")` after that parse.
- **`anUnparseableBodyLeavesThePreviousSnapshotInPlace`**: Parsing `not json at all` after a valid payload leaves the earlier snapshot intact.
  - `GUILD_ROSTER.snapshot()` equals `Map.of("uuid-1", "Metrafish")` after parsing `{"uuid-1": "Metrafish"}` and then the non-JSON body `not json at all`.
- **`nullAndBlankKeysReturnNullRatherThanThrowing`**: `get(null)` and `get("")` return null on both the alias and roster maps.
  - `WYNN_ALIASES.get(k)` is null for `k` = null and `""`.
  - `GUILD_ROSTER.get(k)` is null for `k` = null and `""`.
- **`nonPrimitiveAndEmptyValuesAreDropped`**: Of four entries, only the non-empty string value survives; the empty string, nested object and array are dropped.
  - `GUILD_ROSTER.snapshot()` equals `Map.of("uuid-1", "Metrafish")` after parsing `{"uuid-1": "Metrafish", "uuid-2": "", "uuid-3": {"nested": 1}, "uuid-4": [1, 2]}`: the empty string, object and array values are dropped.

### `PolledJsonTest`

Test: [`PolledJsonTest.java`](../src/test/java/org/wynnvets/fetcher/polling/PolledJsonTest.java) · Subject: [`PolledJson`](../src/client/java/org/wynnvets/fetcher/polling/PolledJson.java)

`PolledJson` is the package-private poller under `PolledJsonMap`, `SupportersPoller` and `LaurelPoller`: it fetches one endpoint on a schedule, parses the body with a caller-supplied function and publishes the immutable result as a snapshot. The suite pins the rule all three rely on, that a snapshot is replaced only by a parse that returns a value, and that a `null` result or a thrown exception leaves it alone. Only `publish(String)` and `snapshot()` are exercised, on instances built by the `poller` factory (a `List<String>` snapshot, never started), so there is no network and no thread.

- **`aColdInstanceHoldsTheInitialValue`**: Before any parse, `snapshot()` returns the initial value it was built with.
  - `poller(initial, parser).snapshot()` is the same instance as `initial`, where `initial` is `List.of("initial")`.
- **`aColdInstanceMayHoldNull`**: A `null` initial value is legal, so a holder can tell "not fetched yet" from an empty value (`LaurelPoller` starts from `null`).
  - `cold.snapshot()` is null, where `cold` is built with a `null` initial value and has never been published to.
- **`aParsedBodyIsPublished`**: Each published body replaces the snapshot with the parser's result.
  - `poll.snapshot()` equals `List.of("first")` after `publish("first")`.
  - `poll.snapshot()` equals `List.of("second")` after `publish("second")`.
- **`aNullResultKeepsTheSnapshot`**: A body the parser answers with `null` leaves the published value in place.
  - `poll.snapshot()` is the same instance as the value read before, after `publish("reject")` follows `publish("good")`.
- **`aThrowingParserKeepsTheSnapshotAndRecovers`**: A body that makes the parser throw leaves the published value in place, and the next good body publishes normally.
  - `poll.snapshot()` is the same instance as the value read before, after `publish("boom")` follows `publish("good")`.
  - `poll.snapshot()` equals `List.of("recovered")` after the following `publish("recovered")`.
- **`snapshotHandsBackOneStableReference`**: Two reads between publishes are the same instance, and a held snapshot is unchanged after the next publish.
  - `poll.snapshot()` is the same instance as `held`, the first read after `publish("first")`, with no publish in between.
  - `held` still equals `List.of("first")` after `publish("second")`.

### `PollingServiceTest`

Test: [`PollingServiceTest.java`](../src/test/java/org/wynnvets/fetcher/polling/PollingServiceTest.java) · Subject: [`PollingService`](../src/client/java/org/wynnvets/fetcher/polling/PollingService.java)

`PollingService` owns a poller's lifecycle: a named daemon scheduled executor that runs a caller-supplied task at a fixed rate, with idempotent `start` and a `stop` that can be followed by a fresh `start`. The suite pins start and stop behaviour, the initial delay, interrupt handling in `stop`, the thread identity, and the guard that keeps an escaping `Error` from cancelling the schedule. The tests run real threads and the Gradle `test` task has no timeout, so every wait is bounded, periods are tens of milliseconds, and assertions rely on latches and tick counts rather than elapsed time. An `@AfterEach` clears the interrupt flag and stops the service. The negative waits (300 ms after a stop, 150 ms before a delayed start) can only fail if the property is actually broken.

- **`startSchedulesTheTask`**: `start()` returns true and the task runs within 2 seconds.
  - `service.start()` is true, for a `PollingService` named `VetsMod-Test-Start` whose task counts down latch `ran` (count 1), initial delay 0, period 20 ms.
  - `ran.await(2, TimeUnit.SECONDS)` is true: the task ran at least once within 2 s.
- **`secondStartIsANoOpAndLeavesNoSecondExecutorRunning`**: A second `start()` returns false; after `stop()`, the tick count stays unchanged for 300 ms, so no second executor leaked.
  - The first `service.start()` is true; the service (`VetsMod-Test-Idempotent`, delay 0, period 20 ms) has a task that increments `ticks` and counts down `firstTick` (count 1).
  - The second `service.start()` is false.
  - `firstTick.await(2, TimeUnit.SECONDS)` is true: the task ran within 2 s.
  - After `service.stop()`, `afterStop` = `ticks.get()` read right after stop, then a 300 ms sleep (`QUIET_MILLIS`): `ticks.get()` equals `afterStop`, so no tick happened after stop (no second executor left running).
- **`stopEndsTheScheduleAndClearsIsRunning`**: `isRunning()` is true after start and false after stop, and the tick count stops increasing for 300 ms.
  - `service.isRunning()` is true right after `service.start()` (service `VetsMod-Test-Stop`, delay 0, period 20 ms).
  - `firstTick.await(2, TimeUnit.SECONDS)` is true: the task ran within 2 s (the task increments `ticks` and counts down `firstTick`, count 1).
  - `service.isRunning()` is false after `service.stop()`.
  - After `afterStop` = `ticks.get()` read after stop and a 300 ms sleep (`QUIET_MILLIS`), `ticks.get()` equals `afterStop`: the task did not fire after stop.
- **`startAfterStopSchedulesOnAFreshExecutor`**: After `stop()`, `start()` returns true again and the task runs on the new schedule.
  - `ran.get().await(2, TimeUnit.SECONDS)` is true: the task ran within 2 s after the first `start()`; `ran` holds a latch of count 1 that the task counts down (service `VetsMod-Test-Restart`, delay 0, period 20 ms).
  - After `service.stop()` and swapping in a fresh latch of count 1, `service.start()` is true.
  - `ran.get().await(2, TimeUnit.SECONDS)` is true: the task ran within 2 s on the fresh latch after the restart.
- **`zeroInitialDelayFiresWellBeforeOnePeriod`**: With zero initial delay and a 5 second period, the task runs within 1 second.
  - `ran.await(1, TimeUnit.SECONDS)` is true: with initial delay 0 and period 5000 ms (service `VetsMod-Test-ZeroDelay`), the task counted down `ran` (count 1) within 1 s, well before the 5 s period.
- **`aNonZeroInitialDelayIsHonoured`**: With a 400 ms initial delay, the task has not run after 150 ms but does run within 2 seconds.
  - `ran.await(150, TimeUnit.MILLISECONDS)` is false: with initial delay 400 ms and period 400 ms (service `VetsMod-Test-DelayedStart`), the task had not counted down `ran` (count 1) within the first 150 ms.
  - `ran.await(2, TimeUnit.SECONDS)` is true: the task counted down `ran` within a further 2 s.
- **`stopReassertsAnInterruptTakenWhileDraining`**: With the caller's interrupt flag set and a task blocked, `stop()` leaves the flag set and interrupts the blocked task via `shutdownNow()`.
  - `taskStarted.await(2, TimeUnit.SECONDS)` is true: the blocking task (service `VetsMod-Test-Interrupt`, delay 0, period 20 ms, which waits up to 30 s on `neverReleased`) began within 2 s.
  - `Thread.interrupted()` is true after the test thread set its own interrupt flag and called `service.stop()`: `stop()` left the caller's interrupt flag set (this call also clears it).
  - `taskInterrupted.await(2, TimeUnit.SECONDS)` is true: the blocked task was interrupted (its catch block counted down `taskInterrupted`) within 2 s after `stop()`.
- **`theTaskRunsOnTheNamedDaemonThread`**: The task runs on a thread named exactly as passed in (`VetsMod-Test-ThreadIdentity`) and that thread is a daemon.
  - `ran.await(2, TimeUnit.SECONDS)` is true: the task ran within 2 s (service `VetsMod-Test-ThreadIdentity`, delay 0, period 20 ms); it records `Thread.currentThread()`'s name and daemon flag, then counts down `ran`.
  - `observedName.get()` equals `"VetsMod-Test-ThreadIdentity"`: the task's thread name is the name passed to the constructor.
  - `observedDaemon.get()` is true: the task's thread is a daemon.
- **`anErrorFromTheTaskDoesNotCancelTheSchedule`**: A task that throws a `NoClassDefFoundError` on its first tick still runs again, and `isRunning()` stays true.
  - The task (service `VetsMod-Test-ErrorGuard`, delay 0, period 20 ms) throws `NoClassDefFoundError` on its first run and counts down `ranAgain` (count 1) on the next; `ranAgain.await(2, TimeUnit.SECONDS)` is true.
  - `service.isRunning()` is true afterwards.
- **`aVirtualMachineErrorEndsTheScheduleAndIsRunningSaysSo`**: A task that throws a `StackOverflowError` ends the schedule, and `isRunning()` turns false.
  - The task (service `VetsMod-Test-VmError`, delay 0, period 20 ms) counts down `thrown` (count 1) and throws `StackOverflowError`; `thrown.await(2, TimeUnit.SECONDS)` is true.
  - Within a bounded 2 s poll, `service.isRunning()` becomes false.
- **`aRefusedRunIsSkippedAndTheScheduleGoesOn`**: While `pollOnlyWhile`'s test answers false nothing runs, and a later tick runs once it answers true. `stopService` sets the test back to always true.
  - After `QUIET_MILLIS` of a 20 ms schedule with the test false, `runs.get()` equals `0`.
  - Once it is true, `ran.await(5, SECONDS)` is true.
- **`pollStaleNowRunsAServiceWhoseOnlyRunWasRefusedAndNotAgain`**: A one-hour service whose first run was refused runs at once on `pollStaleNow`, and a second call leaves it alone.
  - `asked.await(5, SECONDS)` is true: the first run asked, and was refused.
  - After the test allows and `pollStaleNow()`, `ran.await(5, SECONDS)` is true.
  - After a second `pollStaleNow()` and `QUIET_MILLIS`, `runs.get()` equals `1`.

### `StaffRanksPollerTest`

Test: [`StaffRanksPollerTest.java`](../src/test/java/org/wynnvets/fetcher/polling/StaffRanksPollerTest.java) · Subject: [`StaffRanksPoller`](../src/client/java/org/wynnvets/fetcher/polling/StaffRanksPoller.java)

`StaffRanksPoller` caches the staff the server reports online, keyed by lower-cased username, from a periodic `/v1/outbound/staff` fetch, with a push overlay from `staff_online` / `staff_offline` frames on top. The suite pins what one parsed response leaves in that poll cache, through the package-private `parseStaffRanks` and the public `confirmedRankFor`: a name the next response lacks is dropped, a repeated name is kept, an unparseable body changes nothing, and a retired captain is not kept. It also pins the overlay through `applyLiveStaffEvent`, `parseStaffRanks(json, fetchStartedNanos)` and `clearLiveOverlay`: a pushed rank wins over the poll, a poll that started after a push drops it only when the response lacks the name, a nameless offline resolves by uuid, and clearing the overlay leaves the poll map. The swap's atomicity is not pinned. An `@AfterEach` parses `[]` and clears the overlay.

- **`aNameTheNextResponseLacksIsDroppedAndARepeatedOneKept`**: After a response listing Metrafish and Holidaze, a response listing only Metrafish keeps Metrafish and drops Holidaze.
  - `confirmedRankFor("holidaze")` equals `Optional.of("strategist")` after parsing `[{"username": "Metrafish", "rank": "Chief"}, {"username": "Holidaze", "rank": "strategist"}]`.
  - `confirmedRankFor("METRAFISH")` equals `Optional.of("chief")` after then parsing `[{"username": "Metrafish", "rank": "chief"}]`.
  - `confirmedRankFor("Holidaze")` equals `Optional.empty()` after that second parse.
- **`anUnparseableBodyLeavesThePreviousResponseInPlace`**: A non-JSON body after a valid one leaves the valid one's entry.
  - `confirmedRankFor("Metrafish")` equals `Optional.of("owner")` after parsing `[{"username": "Metrafish", "rank": "owner"}]` and then `not json at all`.
- **`aRetiredCaptainIsNotKept`**: A captain entry is dropped by the allowed-ranks check.
  - `confirmedRankFor("Wenweia")` equals `Optional.empty()` after parsing `[{"username": "Wenweia", "rank": "captain"}]`.
- **`anOnlineFrameStillWinsOverAStalePollEntry`**: A pushed rank answers ahead of the poll's.
  - After parsing `[{"username": "Metrafish", "rank": "strategist"}]` and `applyLiveStaffEvent("Metrafish", UUID, "chief", true)`, `confirmedRankFor("metrafish")` equals `Optional.of("chief")`.
- **`aLiveEntryAppliedBeforeTheFetchAndAbsentFromItIsDropped`**: A poll that started after the push and lacks the name drops it.
  - After the push, then `parseStaffRanks("[]", started)` with `started` a second past a `System.nanoTime()` read after it (so a coarse clock cannot give the entry and the start the same tick), `confirmedRankFor("Metrafish")` equals `Optional.empty()`.
- **`aLiveEntryAppliedAfterTheFetchStartedSurvivesIt`**: A push that lands while a poll is in flight survives that poll.
  - With `started` read before the push, after `parseStaffRanks("[]", started)`, `confirmedRankFor("Metrafish")` equals `Optional.of("chief")`.
- **`aLiveEntryTheResponseStillListsSurvives`**: A later poll that still lists the name keeps the pushed rank.
  - After the push and `parseStaffRanks(...)` of `[{"username": "Metrafish", "rank": "strategist"}]` with `started`, `confirmedRankFor("Metrafish")` equals `Optional.of("chief")`.
- **`aNamelessOfflineRemovesTheEntryByUuid`**: A `staff_offline` with no username finds the entry by the uuid its `staff_online` carried, in any case, and clears both caches.
  - After a poll listing Metrafish, the push, and `applyLiveStaffEvent(null, UUID upper-cased, null, false)`, `confirmedRankFor("Metrafish")` equals `Optional.empty()`.
- **`aNamelessOfflineWithAnUnknownUuidChangesNothing`**: A nameless offline whose uuid no push carried leaves the overlay alone.
  - After the push and `applyLiveStaffEvent("", "00000000-0000-0000-0000-000000000000", null, false)`, `confirmedRankFor("Metrafish")` equals `Optional.of("chief")`.
- **`clearLiveOverlayEmptiesOnlyTheOverlay`**: Clearing the overlay leaves the poll map.
  - After a poll listing Holidaze (strategist), a push for Metrafish (chief) and `clearLiveOverlay()`, `confirmedRankFor("Metrafish")` equals `Optional.empty()` and `confirmedRankFor("Holidaze")` equals `Optional.of("strategist")`.

## `org.wynnvets.guild`

### `GuildCheckResultTest`

Test: [`GuildCheckResultTest.java`](../src/test/java/org/wynnvets/guild/GuildCheckResultTest.java) · Subject: [`GuildChecker.GuildCheckResult`](../src/client/java/org/wynnvets/guild/GuildChecker.java)

`GuildCheckResult` is the nested enum that records the outcome of the guild check (unknown, Returners, other guild, guildless) and is stored in the player's config as a raw long. The suite pins that storage mapping: each constant's `persistedValue` is compared against a literal, never against `ordinal()`, and `fromPersistedValue` must invert it and degrade to `UNKNOWN` for anything unrecognised. It also pins `contradicts`, the test the recheck poll clears the cached result on, and `isDefinitive`, the flag a finished guild check passes to `reconcileRegistration`. Only the nested enum is exercised, so the enclosing `GuildChecker` (which reaches `VetsConfig` and Wynntils) is never initialised.

- **`persistedValues_areTheFourStorageLiterals`**: `UNKNOWN`, `RETURNERS`, `OTHER_GUILD` and `GUILDLESS` carry `persistedValue` 0, 1, 2 and 3 respectively.
  - `persistedValue` equals `0L` for `UNKNOWN`, `1L` for `RETURNERS`, `2L` for `OTHER_GUILD`, `3L` for `GUILDLESS`.
- **`fromPersistedValue_roundTripsEveryConstant`**: `fromPersistedValue` of 0 to 3 returns the identical constant (`assertSame`) for each of the four.
  - `fromPersistedValue(v)` is the same instance as `UNKNOWN` for `v` = `0L`, `RETURNERS` for `1L`, `OTHER_GUILD` for `2L`, `GUILDLESS` for `3L`.
- **`fromPersistedValue_unrecognisedFallsBackToUnknown`**: 4, -1, `Long.MAX_VALUE` and `Long.MIN_VALUE` all map to `UNKNOWN` instead of throwing, so a config written by a newer build reads as "not checked yet".
  - `fromPersistedValue(v)` is the same instance as `UNKNOWN` for `v` = `4L`, `-1L`, `Long.MAX_VALUE`, `Long.MIN_VALUE`.
- **`contradicts_isFalseWhenWynntilsAgrees`**: Each stored result agrees with the Wynntils data it describes, so the recheck poll keeps it.
  - `contradicts` is false for `RETURNERS` with `(true, "Returners")`, `OTHER_GUILD` with `(true, "Some Other Guild")` and `GUILDLESS` with `(false, "")`.
- **`contradicts_isTrueWhenWynntilsDisagrees`**: A result from a guild change while disconnected disagrees, so the poll clears it.
  - `contradicts` is true for `RETURNERS` with `(false, "")` and `(true, "Some Other Guild")`, `OTHER_GUILD` with `(false, "")` and `(true, "Returners")`, and `GUILDLESS` with `(true, "Returners")`.
- **`contradicts_unknownDisagreesWithNothing`**: An unchecked result is never cleared as a contradiction.
  - `contradicts` is false for `UNKNOWN` with `(true, "Returners")` and with `(false, "")`.
- **`isDefinitive_isTrueForOtherGuildAndGuildless`**: A result that says the player is outside Returners may retract a guild registration.
  - `isDefinitive()` is true for `OTHER_GUILD`.
  - `isDefinitive()` is true for `GUILDLESS`.
- **`isDefinitive_isFalseForReturnersAndUnknown`**: A Returners answer, and no answer, never retract.
  - `isDefinitive()` is false for `RETURNERS`.
  - `isDefinitive()` is false for `UNKNOWN`.

### `GuildCheckerOwnerTest`

Test: [`GuildCheckerOwnerTest.java`](../src/test/java/org/wynnvets/guild/GuildCheckerOwnerTest.java) · Subject: [`GuildChecker`](../src/client/java/org/wynnvets/guild/GuildChecker.java)

The stored `/gu stats` result and the username of the account that made it (`vetsGuildCheckOwner`) are kept per install, so a world join by a different account must not inherit the result. The suite pins `ownedByOtherAccount(owner, current)`, the pure rule that decides it: an empty owner (a legacy result) is adopted, names compare ignoring case, any other difference is another account. The rest of `GuildChecker` reaches `VetsConfig` and the player and is not covered; calling the static method initializes the class, whose static state has no Minecraft or Fabric dependency.

- **`ownedByOtherAccount_emptyOwner_isALegacyResultAndIsAdopted`**: A result with no recorded owner is never doubted.
  - `ownedByOtherAccount("", "Wenweia")` is false.
  - `ownedByOtherAccount("", "")` is false.
- **`ownedByOtherAccount_sameName_ignoringCase_isNotAnotherAccount`**: The same username in any letter case is the same account.
  - `ownedByOtherAccount("Wenweia", "Wenweia")` is false.
  - `ownedByOtherAccount("Wenweia", "wenweia")` is false.
  - `ownedByOtherAccount("WENWEIA", "wenWEia")` is false.
- **`worldJoinShouldClear_onlyAReturnersResultThatWynntilsNamesAnotherGuildFor`**: At world join only a `RETURNERS` result is cleared on Wynntils' word, and only when Wynntils names another guild; Wynntils' name can be left from an earlier scan, so a `GUILDLESS` or `OTHER_GUILD` result is left to `/gu stats`.
  - True for `(RETURNERS, true, "Other Guild")`; false for `(RETURNERS, true, "Returners")`, `(RETURNERS, false, "")`, `(GUILDLESS, true, "Returners")`, `(OTHER_GUILD, true, "Returners")` and `(UNKNOWN, true, "Other Guild")`.
- **`ownedByOtherAccount_differentName_isAnotherAccount`**: Any other name, including an empty current name, is another account.
  - `ownedByOtherAccount("Wenweia", "Holidaze")` is true.
  - `ownedByOtherAccount("Wenweia", "Wenweia2")` is true.
  - `ownedByOtherAccount("Wenweia", "")` is true.

### `RegistrationTierTest`

Test: [`RegistrationTierTest.java`](../src/test/java/org/wynnvets/guild/RegistrationTierTest.java) · Subject: [`GuildStateManager`](../src/client/java/org/wynnvets/guild/GuildStateManager.java)

The pure parts of the presence registration: which tier a player registers under (`registrationTier`) and when a cached registration is retracted (`shouldRetract`, the rule that an unknown guild state is not ineligibility). `sendRegistrationIfReady` and `reconcileRegistration` read the player, Wynntils and `UnlockManager`, and are not exercised.

- **`returnersRegistersAsGuildWhateverElseHolds`**: Returners wins over every other eligibility.
  - `registrationTier(true, false, false, false)` and `registrationTier(true, true, true, true)` both equal `"guild"`.
- **`honouraryBeatsWaitlist`**: An unlocked honourary registers as `honourary` even when also a guildless waitlister.
  - `registrationTier(false, true, false, false)` and `registrationTier(false, true, true, true)` both equal `"honourary"`.
- **`waitlistNeedsBothGuildlessAndTheUnlock`**: The waitlist tier needs guildless and the waitlist unlock.
  - `registrationTier(false, false, true, true)` equals `"waitlist"`; with guildless false, or with the unlock false, it is null.
- **`anIneligiblePlayerHasNoTier`**: No eligibility gives null.
  - `registrationTier(false, false, false, false)` is null.
- **`aStillEligiblePlayerIsNeverRetracted`**: A player with a tier now keeps the registration (a tier change is an overwrite by `sendRegistrationIfReady`).
  - `shouldRetract("guild", "guild", true)`, `("waitlist", "waitlist", false)` and `("guild", "waitlist", true)` are all false.
- **`nothingCachedMeansNothingToRetract`**: No cached tier means nothing to retract.
  - `shouldRetract(null, null, true)` and `(null, null, false)` are false.
- **`aCachedGuildRegistrationIsRetractedOnlyWhenTheGuildStateIsDefinitive`**: An unknown guild state is not ineligibility.
  - `shouldRetract(null, "guild", true)` is true; `shouldRetract(null, "guild", false)` is false.
- **`aCachedWaitlistOrHonouraryRegistrationIsRetractedEitherWay`**: These depend on the auth tier alone.
  - `shouldRetract(null, "waitlist", ...)` and `(null, "honourary", ...)` are true for both values of `definitive`.

### `ReturnersReauthTest`

Test: [`ReturnersReauthTest.java`](../src/test/java/org/wynnvets/guild/ReturnersReauthTest.java) · Subject: [`ReturnersReauth`](../src/client/java/org/wynnvets/guild/ReturnersReauth.java)

`ReturnersReauth` re-sends the auth frame when the player joins Returners mid-session. The suite pins its pure parts: `shouldReauth`, the condition each attempt sends on; `isTransient`, which failure details count as temporary-server failing to reach dazebot's introspection rather than a verdict on the key; the in-progress window a join opens (`windowEnd`, `inProgressAt`), which the invite gate reads; and the disconnect fence. `onJoinedReturners` and its attempts read `UnlockManager`, `V1ApiManager` and Wynntils' tick scheduler and are not exercised; `UnlockManager.TIER_MEMBER` is a compile-time constant, so `shouldReauth` does not load `UnlockManager`.

- **`shouldReauth_sendsForAStoredUnrejectedKeyOnALiveSocketBelowMember`**: With a stored, unrejected key and the socket up, every tier but `member` re-sends, including no tier at all.
  - `shouldReauth(true, true, tier, false)` is true for `tier` = `waitlist`, `honourary`, `other` and the empty string.
- **`shouldReauth_eachMissingConditionBlocksIt`**: No key, the socket down, a rejected key, or the `member` tier each stop it.
  - `shouldReauth(false, true, "waitlist", false)`, `shouldReauth(true, false, "waitlist", false)`, `shouldReauth(true, true, "waitlist", true)` and `shouldReauth(true, true, "member", false)` are each false.
- **`isTransient_holdsForEachIntrospectionFailure`**: Every introspection reason temporary-server's provider produces, as the auth handler wraps it, is transient.
  - `isTransient` is true for `auth rejected: introspection unavailable: ConnectTimeout`, `… introspection HTTP 502`, `… introspection bad payload`, `… introspection misconfigured (401)` and `… introspection disabled at dazebot`.
- **`isTransient_failsForAVerdictOnTheKeyAndForNonAuthDetails`**: A rejection of the key, a non-auth refusal and null are not transient.
  - `isTransient` is false for `auth rejected: revoked`, `auth rejected: unknown key`, `auth rejected: empty key`, `Authentication required` and `null`.
- **`fenced_runsWhenNoResetCameBetween`**: A fenced body runs when no reset came after its generation was read.
  - after `fenced(generation(), …).run()`, the counter equals 1.
- **`aJoinsReauthIsInProgressUntilItsRetryAndTheAckGraceHavePassed`**: A join at `t` opens a window ending at `t` + 330 s + 30 s.
  - `windowEnd(t)` equals `t + 360000`; `inProgressAt` is true at `t` and at `t + RETRY_DELAY_MS`, false at the end, and false at `t` with no window (`0`).
- **`aResetClosesTheWindow`**: A window opened a minute ahead (`openWindowUntil`) is in progress, and `reset()` closes it.
  - `isInProgress()` is true after `openWindowUntil(now + 60000)` and false after `reset()`.
- **`fenced_dropsTheRetryAfterAReset`**: A body fenced before a `reset()` does nothing after it.
  - after `fenced(generation(), …)`, `reset()`, then `run()`, the counter equals 0.

### `StaffRankCheckerTest`

Test: [`StaffRankCheckerTest.java`](../src/test/java/org/wynnvets/guild/StaffRankCheckerTest.java) · Subject: [`StaffRankChecker`](../src/client/java/org/wynnvets/guild/StaffRankChecker.java)

`StaffRankChecker` decides whether the player is guild staff by running `/gu rank` and classifying Wynncraft's reply. The suite covers its three package-private response predicates, `isStaffRankUnauthorizedResponse` (three required fragments), `isStaffRankAuthorizedResponse` (two required fragments) and `isNotInGuildResponse` (one, the captured guildless reply), the combined `isStaffRankReply` that `ChatLogMixin` hides replies with, and the pure `shouldClearStaffFlag` decision. It pins that all three predicates are case-insensitive, need every fragment with the first at the start of the line, so a reply quoted after a name does not match, and return false for null or empty input, that they never fire on each other's real server lines, and that case folding uses `Locale.ROOT` so a Turkish default locale does not break recognition. The locale tests set `Locale.setDefault` and an `@AfterEach` restores it.

- **`unauthorized_matchesTheRealServerLine`**: "You must be a Captain or higher to use this command!" is recognised as the unauthorized response.
  - `StaffRankChecker.isStaffRankUnauthorizedResponse(UNAUTHORIZED)` is true, where `UNAUTHORIZED` = `"You must be a Captain or higher to use this command!"`.
- **`unauthorized_foldsCase`**: The all-upper-case and title-case forms of the refusal still match, because the predicate does its own lower-casing.
  - `isStaffRankUnauthorizedResponse("YOU MUST BE A CAPTAIN OR HIGHER TO USE THIS COMMAND!")` is true.
  - `isStaffRankUnauthorizedResponse("You Must Be A Captain Or Higher To Use This Command!")` is true.
- **`unauthorized_requiresAllThreeFragments`**: Replacing "Captain" with "Chief", dropping the "to use this command" clause, or dropping the "you must be a" clause each make the predicate return false.
  - `isStaffRankUnauthorizedResponse("You must be a Chief or higher to use this command!")` is false (rank word not Captain).
  - `isStaffRankUnauthorizedResponse("You must be a Captain!")` is false (no trailing clause).
  - `isStaffRankUnauthorizedResponse("Captain Holidaze asked you to use this command")` is false (no opening clause).
- **`unauthorized_nullAndEmpty`**: `null` and the empty string return false.
  - `isStaffRankUnauthorizedResponse(null)` is false.
  - `isStaffRankUnauthorizedResponse("")` is false.
- **`authorized_matchesTheRealServerLine`**: "Invalid arguments, try: /gu rank [name] [rank]" is recognised as the authorized response.
  - `StaffRankChecker.isStaffRankAuthorizedResponse(AUTHORIZED)` is true, where `AUTHORIZED` = `"Invalid arguments, try: /gu rank [name] [rank]"`.
- **`authorized_requiresBothFragments`**: "Invalid arguments, try: /gu list" and the bare "/gu rank [name] [rank]" both return false.
  - `isStaffRankAuthorizedResponse("Invalid arguments, try: /gu list")` is false (the rank arguments are missing).
  - `isStaffRankAuthorizedResponse("/gu rank [name] [rank]")` is false (the error prefix is missing).
- **`authorized_matchesTheLiteralBracketsNotAPattern`**: A usage line with the placeholders filled in ("/gu rank Metrafish Captain") does not match, since the square brackets are literal substring text.
  - `isStaffRankAuthorizedResponse("Invalid arguments, try: /gu rank Metrafish Captain")` is false (placeholders filled in, so the literal `[name] [rank]` is absent).
- **`authorized_nullAndEmpty`**: `null` and the empty string return false.
  - `isStaffRankAuthorizedResponse(null)` is false.
  - `isStaffRankAuthorizedResponse("")` is false.
- **`notInGuild_matchesTheCapturedLine`**: The guildless reply captured in game is recognised.
  - `StaffRankChecker.isNotInGuildResponse(NOT_IN_GUILD)` is true, where `NOT_IN_GUILD` = `"You must be in a guild to use this."`.
- **`notInGuild_foldsCase`**: The predicate does its own lower-casing.
  - `isNotInGuildResponse("YOU MUST BE IN A GUILD TO USE THIS.")` is true.
- **`notInGuild_rejectsTheOtherTwoRepliesAndNoise`**: The other two replies, a similar refusal, null and the empty string do not match.
  - `isNotInGuildResponse(UNAUTHORIZED)`, `isNotInGuildResponse(AUTHORIZED)`, `isNotInGuildResponse("You must be a member to use this.")`, `isNotInGuildResponse(null)` and `isNotInGuildResponse("")` are all false.
- **`staffRankReply_coversAllThreeRepliesAndNothingElse`**: `isStaffRankReply` is any of the three predicates.
  - True for `UNAUTHORIZED`, `AUTHORIZED` and `NOT_IN_GUILD`; false for `"Guild Since: 2020-01-01"`, null and the empty string.
- **`staffRankReply_rejectsAReplyQuotedAfterAName`**: None of the three real replies counts after `Metrafish: `, the shape of a player's line.
  - `isStaffRankReply("Metrafish: " + UNAUTHORIZED)`, `(… + AUTHORIZED)` and `(… + NOT_IN_GUILD)` are false.
- **`clearsTheFlagOnlyForACachedStaffMemberAndTheSignal`**: A flag is dropped only when one is cached and the guild-left or guildless signal fired.
  - `shouldClearStaffFlag(true, true)` is true; `(true, false)`, `(false, true)` and `(false, false)` are false.
- **`theTwoPredicatesDoNotBothFireOnEitherRealLine`**: Neither of the unauthorized, authorized and not-in-a-guild predicates fires on another's real line, so the else-branches in message processing cannot be shadowed.
  - `isStaffRankAuthorizedResponse(UNAUTHORIZED)` is false.
  - `isStaffRankUnauthorizedResponse(AUTHORIZED)` is false.
  - `isStaffRankUnauthorizedResponse(NOT_IN_GUILD)` and `isStaffRankAuthorizedResponse(NOT_IN_GUILD)` are false.
- **`authorized_survivesATurkishDefaultLocaleOnTheRealServerLine`**: Regression guard: with the default locale set to Turkish, the authorized line (capital I in "Invalid") still matches.
  - with the default locale set to `tr`, `isStaffRankAuthorizedResponse(AUTHORIZED)` is true.
- **`unauthorized_survivesATurkishDefaultLocaleEvenShouted`**: Under a Turkish default, the unauthorized line matches both as-is and upper-cased with `Locale.ROOT`.
  - with the default locale set to `tr`, `isStaffRankUnauthorizedResponse(UNAUTHORIZED)` is true.
  - with the default locale set to `tr`, `isStaffRankUnauthorizedResponse(UNAUTHORIZED.toUpperCase(Locale.ROOT))` is true.

## `org.wynnvets.items`

### `ItemDefinitionsTest`

Test: [`ItemDefinitionsTest.java`](../src/test/java/org/wynnvets/items/ItemDefinitionsTest.java) · Subject: [`ItemDefinitions`](../src/client/java/org/wynnvets/items/ItemDefinitions.java), [`definitions.yml`](../src/client/resources/definitions.yml)

`ItemDefinitions` loads per-category lists of item-name regexes (legacy, no-lore legacy, misc legacy, unenchanted, not-pedestal, not-junk, new-format override, blocked screen titles, inventory suppressors), plus the `min_rerolls` filter/threshold pairs, from `definitions.yml` and answers name-matching queries against them. The suite pins per-pattern case sensitivity, full-match semantics, every section dropping an empty entry, the `isLegacy` veto in `isUnenchanted`, every name and title predicate answering false for null, a repeated section failing the parse, and how YAML quoting reaches the regex. It loads the real `definitions.yml` from the classpath in a static initialiser, appends small YAML fixtures through the package-private `parse(InputStream)`, and reloads the real file after every test, since `load()` clears all collections.

- **`isLegacy_caseSensitivityIsPerPatternNotPerCategory`**: "SANTA HAT" and "santa hat" match the `(?i)` Santa Hat entry, while "Wolf Fang" and "Corrupted Treasure" match only in their exact case.
  - `ItemDefinitions.isLegacy("SANTA HAT")` is true (the real file's `(?i)^Santa Hat.*$` entry folds case)
  - `ItemDefinitions.isLegacy("santa hat")` is true
  - `ItemDefinitions.isLegacy("Wolf Fang")` is true (real-file entry `^Wolf Fang$`, no `(?i)`)
  - `ItemDefinitions.isLegacy("wolf fang")` is false
  - `ItemDefinitions.isLegacy("WOLF FANG")` is false
  - `ItemDefinitions.isLegacy("Corrupted Treasure")` is true (real-file entry `^Corrupted Treasure$`, no `(?i)`)
  - `ItemDefinitions.isLegacy("corrupted treasure")` is false
- **`isNotJunk_sameSplitInADifferentCategory`**: "leather" and "Leather" both match the `(?i)` entry, but "Tanned Sunfish" matches and "tanned sunfish" does not.
  - `ItemDefinitions.isNotJunk("leather")` is true (real-file entry `(?i)^Leather$`)
  - `ItemDefinitions.isNotJunk("Leather")` is true
  - `ItemDefinitions.isNotJunk("Tanned Sunfish")` is true (real-file entry `^Tanned Sunfish$`, no `(?i)`)
  - `ItemDefinitions.isNotJunk("tanned sunfish")` is false
- **`predicatesRequireAFullMatchNotASubstring`**: With an unanchored fixture pattern "Anchorless", the exact name matches but "My Anchorless Probe" does not, showing `matches()` rather than `find()`.
  - After parsing a fixture whose `definitions` list holds the unanchored pattern `Anchorless`, `ItemDefinitions.isLegacy("Anchorless")` is true
  - With that same fixture, `ItemDefinitions.isLegacy("My Anchorless Probe")` is false (the pattern must match the whole name, not a substring)
- **`isUnenchanted_isVetoedByIsLegacy`**: A name present in both `definitions` and `unenchanted` is legacy and not unenchanted, while a name only in `unenchanted` still answers true.
  - After parsing a fixture with `^VetoProbe$` in `definitions` and `unenchanted`, and `^VetoOnly$` in `unenchanted` only, `ItemDefinitions.isLegacy("VetoProbe")` is true
  - `ItemDefinitions.isUnenchanted("VetoProbe")` is false (a name that is legacy is not unenchanted, though it is in the unenchanted list)
  - `ItemDefinitions.isUnenchanted("VetoOnly")` is true (in the unenchanted list and not legacy)
- **`everySectionDropsAnEmptyEntry`**: An empty entry in any of the nine pattern sections is dropped, so no predicate answers true for the empty name, and the section's other entries still load.
  - After parsing a fixture with `""` under every pattern section (and `"^SuppressorProbe$"` under `inventory_suppressors`), `ItemDefinitions.isLegacy("")`, `isMiscLegacy("")`, `isNoLoreLegacy("")`, `isNewFormatOverride("")`, `isUnenchanted("")`, `isNotJunk("")`, `isNotPedestal("")`, `isBlockedScreenTitle("")` and `isInventorySuppressor("")` are each false (9 assertions)
  - With that same fixture, `ItemDefinitions.isInventorySuppressor("SuppressorProbe")` is true
- **`aRegexBackslashSurvivesInSingleQuotes`**: A single-quoted `'^Q\?$'` keeps its backslash, so it matches "Q?" and not "Q", and the real file's `???` entry matches `isUnenchanted("???")`.
  - After parsing a fixture with the single-quoted entry `'^Q\?$'` under `definitions`, `ItemDefinitions.isLegacy("Q?")` is true (the backslash is kept, so the regex matches a literal `?`)
  - With that same fixture, `ItemDefinitions.isLegacy("Q")` is false
  - `ItemDefinitions.isUnenchanted("???")` is true (the real file's single-quoted entry `'^\?\?\?$'`)
- **`theRealFileParsesWithoutError`**: Parsing the classpath `definitions.yml` directly, with nothing catching exceptions, completes without throwing.
  - Passes as long as `ItemDefinitions.parse` of the classpath resource `/definitions.yml` completes without throwing
- **`aDoubleQuotedBackslashThatIsNotAYamlEscapeFailsTheParse`**: A double-quoted `"^Q\?$"` makes `parse` throw `YAMLException`, since `\?` is not a YAML escape.
  - Parsing a fixture with the double-quoted entry `"^Q\?$"` under `definitions` throws `YAMLException` (`\?` is not a YAML escape)
- **`aRepeatedSectionFailsTheParse`**: A section named twice in one mapping makes `parse` throw `YAMLException` instead of letting the second list replace the first, and nothing from that document loads.
  - Parsing a fixture with `definitions: - "^FirstProbe$"` followed by a second `definitions: - "^SecondProbe$"` throws `YAMLException`
  - Afterwards `ItemDefinitions.isLegacy("FirstProbe")` and `ItemDefinitions.isLegacy("SecondProbe")` are both false
- **`aYamlEscapeInDoubleQuotesIsDecodedBeforeTheRegexSeesIt`**: A double-quoted `\_` is decoded by YAML to a no-break space (matches "A" plus U+00A0 plus "B", not "A_B"), and the real file's Fierté entry matches both "Fierté" and "fierté".
  - After parsing a fixture with the double-quoted entry `"^A\_B$"` under `definitions`, `ItemDefinitions.isLegacy("A" + U+00A0 + "B")` is true (YAML decodes `\_` to U+00A0)
  - With that same fixture, `ItemDefinitions.isLegacy("A_B")` is false (the regex never saw `\_` as a plain underscore)
  - `ItemDefinitions.isNoLoreLegacy("Fierté")` is true (real-file `no_lore_legacy` entry `(?i)^Fierté$`, whose double-quoted YAML escape decodes to `é`)
  - `ItemDefinitions.isNoLoreLegacy("fierté")` is true (`(?i)` folds the ASCII letters)
- **`sectionsEndAtTheDocumentSeparator`**: An entry after a `---` document break that is a bare list names no category and is dropped, while the entry before the break is kept.
  - After parsing a fixture with `definitions: - "^BeforeSeparator$"`, then `---`, then a bare list `- "^AfterSeparator$"`, `ItemDefinitions.isLegacy("BeforeSeparator")` is true
  - With that same fixture, `ItemDefinitions.isLegacy("AfterSeparator")` is false (the bare-list document names no category and is dropped)
- **`anUnknownSectionNameIsSilentlyIgnored`**: A misspelled section header ("defnitions") loses every pattern under it without an error, so the probe name does not match.
  - After parsing a fixture whose section is misspelled `defnitions:` and holds `"^TypoProbe$"`, `ItemDefinitions.isLegacy("TypoProbe")` is false
- **`noPredicateMatchesNull`**: Every predicate answers false for a null name or title rather than throwing.
  - `ItemDefinitions.isLegacy(null)`, `isMiscLegacy(null)`, `isNoLoreLegacy(null)`, `isNewFormatOverride(null)`, `isUnenchanted(null)`, `isNotJunk(null)`, `isNotPedestal(null)`, `isBlockedScreenTitle(null)` and `isInventorySuppressor(null)` are each false (9 assertions)
- **`eachCategoryIsPopulatedAndAnswersFromTheRealFile`**: One known name per remaining category from the real file, such as "Rotten Flesh", "Gunpowder", "Cycle" and "Permissions for Bob", returns true from its predicate.
  - `ItemDefinitions.isNoLoreLegacy("Rotten Flesh")` is true
  - `ItemDefinitions.isMiscLegacy("Gunpowder")` is true
  - `ItemDefinitions.isUnenchanted("Cycle")` is true
  - `ItemDefinitions.isNotPedestal("Armour Merchant")` is true
  - `ItemDefinitions.isNotJunk("Rubble")` is true
  - `ItemDefinitions.isNewFormatOverride("Skeleton Key")` is true
  - `ItemDefinitions.isBlockedScreenTitle("Permissions for Bob")` is true
  - `ItemDefinitions.isInventorySuppressor("Block Bank")` is true
- **`categoriesAreIndependentOfEachOther`**: "Corrupted Treasure" is legacy but not no-lore legacy, misc legacy or not-junk.
  - `ItemDefinitions.isLegacy("Corrupted Treasure")` is true
  - `ItemDefinitions.isNoLoreLegacy("Corrupted Treasure")` is false
  - `ItemDefinitions.isMiscLegacy("Corrupted Treasure")` is false
  - `ItemDefinitions.isNotJunk("Corrupted Treasure")` is false
- **`miscBucketNamesAreMiscLegacyAndOnlyMiscLegacy`**: Each of the ten Misc Bucket names is in `misc_definitions` and not in `definitions`.
  - for each of "Stitched Flesh", "Aqua Dust", "Flamingo Feather", "Uncraftable Potion", "Cralozide Crystal", "Sunflower Seeds", "Pigman Meat", "Broken Amulet", "Shattered Crystal" and "Cobblestone", `ItemDefinitions.isMiscLegacy(name)` is true (10 assertions)
  - for the same ten names, `ItemDefinitions.isLegacy(name)` is false (a name match alone must not flag them; the Misc. Item rarity line is required) (10 assertions)
- **`miscBucketNamesAreExactAndCaseFolded`**: The new entries fold case but need a full match, so lookalike and prefix names do not match.
  - `ItemDefinitions.isMiscLegacy("aqua dust")` is true (the entry has `(?i)`)
  - `ItemDefinitions.isMiscLegacy("Aqua Dust Shard")` is false
  - `ItemDefinitions.isMiscLegacy("Cobblestone Slab")` is false
  - `ItemDefinitions.isMiscLegacy("Mossy Cobblestone")` is false
  - `ItemDefinitions.isMiscLegacy("Flamingo")` is false
  - `ItemDefinitions.isMiscLegacy("Lava")` is false
- **`vanillaMushroomsAreMiscLegacyAndOnlyMiscLegacy`**: "Brown Mushroom" and "Red Mushroom" are in `misc_definitions` as exact names and not in `definitions`.
  - for each of "Brown Mushroom" and "Red Mushroom", `ItemDefinitions.isMiscLegacy(name)` is true and `ItemDefinitions.isLegacy(name)` is false (4 assertions)
  - `ItemDefinitions.isMiscLegacy("Brown Mushroom Block")` is false
  - `ItemDefinitions.isMiscLegacy("Red Mushroom Block")` is false
- **`aPlainFeatherIsNotLegacy`**: A plain "Feather" is legacy under no definition, while the misc bucket's "Flamingo Feather" still is.
  - `ItemDefinitions.isLegacy("Feather")` and `ItemDefinitions.isMiscLegacy("Feather")` are false
  - `ItemDefinitions.isMiscLegacy("Flamingo Feather")` is true
- **`wolfsFangIsNoLoreLegacyInBothApostropheForms`**: The loreless "Wolf's Fang" is no-lore legacy with a straight or typographic apostrophe, but not legacy by name alone and not the existing "Wolf Fang" entry.
  - `ItemDefinitions.isNoLoreLegacy("Wolf's Fang")` is true
  - `ItemDefinitions.isNoLoreLegacy("Wolf" + U+2019 + "s Fang")` is true
  - `ItemDefinitions.isLegacy("Wolf's Fang")` is false
  - `ItemDefinitions.isNoLoreLegacy("Wolf Fang")` is false
  - `ItemDefinitions.isNoLoreLegacy("Wolf's Fangs")` is false
- **`vibrantAugmentIsLegacyByNameAlone`**: "Vibrant Augment" (a removed modern ingredient) is legacy by name in any case, and near names are not.
  - `ItemDefinitions.isLegacy("Vibrant Augment")` is true
  - `ItemDefinitions.isLegacy("vibrant augment")` is true (the entry has `(?i)`)
  - `ItemDefinitions.isLegacy("Vibrant Augments")` is false
  - `ItemDefinitions.isLegacy("Vibrant")` is false
  - `ItemDefinitions.isLegacy("Augment")` is false
- **`warpedMountIsLegacyButWorkingMountNamesAreNot`**: The broken "Warped Mount" is legacy by name, while working mounts, which have names of their own (Horse Saddle, Meteor's Saddle), are in no list.
  - `ItemDefinitions.isLegacy("Warped Mount")` is true
  - `ItemDefinitions.isLegacy("warped mount")` is true (the entry has `(?i)`)
  - `ItemDefinitions.isLegacy("Warped Mount of Wynn")` is false
  - `ItemDefinitions.isLegacy("Horse Saddle")` is false
  - `ItemDefinitions.isLegacy("Meteor's Saddle")` is false
  - `ItemDefinitions.isMiscLegacy("Horse Saddle")` is false
  - `ItemDefinitions.isNoLoreLegacy("Meteor's Saddle")` is false
- **`itemsConfirmedNotLegacyAreInNoNameList`**: The Juggernaut, Sacred, Quicksand Crossers (with and without a Wynntils percentage suffix) and Replica Hallowynn Mask are in none of the three legacy-name lists.
  - for each of "The Juggernaut", "Sacred", "Quicksand Crossers", "Quicksand Crossers [30.0%]" and "Replica Hallowynn Mask", `ItemDefinitions.isLegacy(name)` is false (5 assertions)
  - for the same five names, `ItemDefinitions.isMiscLegacy(name)` is false (5 assertions)
  - for the same five names, `ItemDefinitions.isNoLoreLegacy(name)` is false (5 assertions)
- **`theHallowynnMaskItselfStaysLegacy`**: "Hallowynn Mask" is legacy in any case, but its replica is not.
  - `ItemDefinitions.isLegacy("Hallowynn Mask")` is true
  - `ItemDefinitions.isLegacy("hallowynn mask")` is true (the entry has `(?i)`)
  - `ItemDefinitions.isLegacy("Replica Hallowynn Mask")` is false
- **`wynnterFairItemsAreLegacyButTheCookieIsNot`**: A name that starts with "Wynnter Fair" is legacy, except the "Wynnter Fair Cookie", a current item the fair sells.
  - `ItemDefinitions.isLegacy("Wynnter Fair Cookie")` is false
  - `ItemDefinitions.isLegacy("wynnter fair cookie")` is false (the entry has `(?i)`, so its exemption folds case too)
  - `ItemDefinitions.isLegacy("Wynnter Fair Probe")` is true (only the cookie is exempt)
- **`galleonsGraveyardPassIsLegacyButTheSeaskipperTicketElementIsNot`**: A real "Galleon's Graveyard Pass" is legacy, the Seaskipper menu's "Galleon's Graveyard Pass for 16" ticket element (cost suffix) is not.
  - `ItemDefinitions.isLegacy("Galleon's Graveyard Pass")` is true
  - `ItemDefinitions.isLegacy("galleon's graveyard pass")` is true (the entry has `(?i)`)
  - `ItemDefinitions.isLegacy("Galleon's Graveyard Pass for 16" + U+00B2)` is false (the UI element's normalised name; U+00B2 is the coin glyph)
  - `ItemDefinitions.isLegacy("Galleon's Graveyard Pass for 16")` is false
  - `ItemDefinitions.isLegacy("Galleon's Graveyard Pass for 4")` is false
- **`otherBoatPassesStayLegacy`**: Other boat passes still match the `Boat Pass$` entry, and a cost-suffixed one never matched it.
  - `ItemDefinitions.isLegacy("Selchar Boat Pass")` is true (a real pass)
  - `ItemDefinitions.isLegacy("Some Island Boat Pass")` is true
  - `ItemDefinitions.isLegacy("Selchar Boat Pass for 16" + U+00B2)` is false
- **`everyPartyFinderViewIsABlockedScreen`**: The Party Finder's four views, titled with a spacer and one glyph, are blocked screens; its match-found screen is not.
  - `ItemDefinitions.isBlockedScreenTitle(U+CFFE4 + U+E03F)` (Queue, the title in an item dump) is true
  - the same with U+E03D (Create), U+E03E (Join) and U+E040 (Search) in place of U+E03F is true (3 assertions)
  - `ItemDefinitions.isBlockedScreenTitle(U+CFFE0 + U+E041)` (match found) is false
  - `ItemDefinitions.isBlockedScreenTitle(U+CFFE4 + U+E03F + " Bob")` is false (the pattern must match the whole title)
- **`blockBankIsAnInventorySuppressor`**: "Block Bank" is an inventory suppressor; case variants, longer names and near names are not.
  - `ItemDefinitions.isInventorySuppressor("Block Bank")` is true (real-file entry `^Block Bank$`)
  - `ItemDefinitions.isInventorySuppressor("block bank")` is false (no `(?i)`)
  - `ItemDefinitions.isInventorySuppressor("Block Banker")` is false
  - `ItemDefinitions.isInventorySuppressor("Block of Quartz")` is false
  - `ItemDefinitions.isInventorySuppressor("Bank")` is false
  - `ItemDefinitions.isInventorySuppressor("Account Bank")` is false
- **`inventorySuppressorsAreAnIndependentCategory`**: "Block Bank" is in no legacy list, and an unrelated legacy name is not a suppressor.
  - `ItemDefinitions.isLegacy("Block Bank")` is false
  - `ItemDefinitions.isMiscLegacy("Block Bank")` is false
  - `ItemDefinitions.isNoLoreLegacy("Block Bank")` is false
  - `ItemDefinitions.isInventorySuppressor("Skeleton Key")` is false
- **`minRerolls_givesTheThresholdOfAMatchingFilter`**: A `min_rerolls` entry's threshold is returned for a name its filter matches, and 0 for an unlisted name or null.
  - After parsing a fixture with filter `^RerollProbe$` and threshold 3, `ItemDefinitions.minRerolls("RerollProbe")` equals 3
  - `ItemDefinitions.minRerolls("Unlisted Probe")` equals 0
  - `ItemDefinitions.minRerolls(null)` equals 0
- **`minRerolls_takesTheHighestThresholdOfOverlappingFilters`**: When several filters match one name, the highest threshold applies, whatever the entry order.
  - With filters `^Overlap.*$` (2), `^Overlap Probe$` (5) and `(?i)^overlap probe$` (4): `ItemDefinitions.minRerolls("Overlap Probe")` equals 5
  - `ItemDefinitions.minRerolls("Overlap Other")` equals 2 (only the first filter matches)
- **`minRerolls_skipsMalformedEntriesAndKeepsTheRest`**: A `min_rerolls` entry that is a bare string, lacks `filter` or `threshold`, or has a quoted, zero, negative threshold or an empty filter is dropped; a valid entry beside them, with an extra key, still loads.
  - `ItemDefinitions.minRerolls(name)` equals 0 for "BareStringProbe", "NoThresholdProbe", "TextThresholdProbe" (threshold `"2"`), "ZeroThresholdProbe" and "NegativeThresholdProbe" (5 assertions)
  - `ItemDefinitions.minRerolls("")` equals 0 (the empty filter is dropped)
  - `ItemDefinitions.minRerolls("ValidProbe")` equals 2 (its extra `note` key is ignored)
- **`minRerolls_filterMustMatchTheWholeName`**: An unanchored filter still has to match the whole name, as in every other section.
  - With filter `Partial Probe` (threshold 2): `ItemDefinitions.minRerolls("Partial Probe")` equals 2
  - `ItemDefinitions.minRerolls("A Partial Probe Chestplate")` equals 0
- **`theRealFileListsTheSolidifiedChestplate`**: The real file gives the Solidified Chestplate a threshold of 2 (no current copy has fewer rerolls), and only for that exact name.
  - `ItemDefinitions.minRerolls("Solidified Chestplate")` equals 2
  - `ItemDefinitions.minRerolls("Solidified Chestplates")` equals 0
- **`load_isIdempotentAndDiscardsParsedInFixtures`**: After parsing a "ReloadProbe" fixture and calling `load()`, the probe no longer matches, "Wolf Fang" matches, and a second `load()` leaves that unchanged.
  - After parsing a fixture with `^ReloadProbe$` under `definitions`, `ItemDefinitions.isLegacy("ReloadProbe")` is true
  - After `ItemDefinitions.load()`, `ItemDefinitions.isLegacy("ReloadProbe")` is false (`load()` clears before refilling)
  - After that `load()`, `ItemDefinitions.isLegacy("Wolf Fang")` is true (the real file is back)
  - After a second `ItemDefinitions.load()`, `ItemDefinitions.isLegacy("Wolf Fang")` is true

### `LegacyLoreTextTest`

Test: [`LegacyLoreTextTest.java`](../src/test/java/org/wynnvets/items/LegacyLoreTextTest.java) · Subject: [`LegacyLoreText`](../src/client/java/org/wynnvets/items/LegacyLoreText.java)

`LegacyLoreText` holds the string-level rules the legacy-item code applies to tooltip and lore text. They live outside `LegacyItemHandler` and `LegacyEnchantmentRenderer` because those two initialise `ItemStack` in their static initialisers, which the unit-test runtime (no Minecraft bootstrap) cannot do. Every test passes plain strings; the boxed-header tests build their input with a small `boxedHeader` helper that mimics Wynncraft's fill run, back-kern and foreground letters, and the ribbon tests use the old Llevigar Pinot's dumped `banner/ribbon` run (`CAPTURED_VINTAGE_RIBBON`) and a `ribbon` helper that builds one the same way.

- **`betaLevelLine_acceptsBothCapitalisationsOfMin`**: "Lv. min: 26", Dental Floss's "Lv. Min: 26" and the dotless "Lv min: 5" are beta level lines.
  - `LegacyLoreText.isBetaLevelLine("Lv. min: 26")` is true
  - `LegacyLoreText.isBetaLevelLine("Lv. Min: 26")` is true (Dental Floss's spelling)
  - `LegacyLoreText.isBetaLevelLine("Lv min: 5")` is true (the dot is optional)
- **`decodeBoxLabel_readsTheForegroundLettersAndDropsTheRest`**: The foreground glyphs U+E000 to U+E019 decode to A to Z; the fill glyphs, kerns, spaces and null decode to nothing.
  - `LegacyLoreText.decodeBoxLabel(boxedHeader("POWDER SOCKETS"))` equals "POWDERSOCKETS" (`boxedHeader` builds a fill run, back-kern and foreground letters as Wynncraft does)
  - `LegacyLoreText.decodeBoxLabel(boxedHeader("LEGACY RARE"))` equals "LEGACYRARE"
  - `LegacyLoreText.decodeBoxLabel("This item has no available")` equals ""
  - `LegacyLoreText.decodeBoxLabel(null)` equals ""
  - `LegacyLoreText.decodeBoxLabel("U+E000 x U+E019")` equals "AZ" (the two ends of the range)
  - `LegacyLoreText.decodeBoxLabel("U+E01A")` equals "" (one past Z is not a letter)
- **`powderSocketsHeader_isRecognisedAndNothingElseIs`**: Wynncraft's POWDER SOCKETS header (with a 0/0 or 0/3 count) is recognised; vetsmod's own LEGACY ENCHANTMENTS header, the rarity box, plain text and null are not.
  - `LegacyLoreText.isPowderSocketsHeader(boxedHeader("POWDER SOCKETS") + "0/0")` is true
  - `LegacyLoreText.isPowderSocketsHeader(boxedHeader("POWDER SOCKETS") + "0/3")` is true
  - `LegacyLoreText.isPowderSocketsHeader(boxedHeader("LEGACY ENCHANTMENTS") + "1/1")` is false
  - `LegacyLoreText.isPowderSocketsHeader(boxedHeader("LEGACY RARE CHESTPLATE"))` is false
  - `LegacyLoreText.isPowderSocketsHeader("This item has no available")` is false
  - `LegacyLoreText.isPowderSocketsHeader("Powder Sockets")` is false (plain text is not a box)
  - `LegacyLoreText.isPowderSocketsHeader(null)` is false
- **`veteranBox_isRecognisedBesideAnyTierAndNothingElseIs`**: A VETERAN box is found beside each of the five store tiers and on its own; a tier alone, another collection, plain text and null are not it.
  - `LegacyLoreText.isVeteranBox(boxedHeader(tier) + " " + boxedHeader("VETERAN"))` is true for COMMON, RARE, EPIC, GODLY and BLACK MARKET
  - `LegacyLoreText.isVeteranBox(boxedHeader(tier))` is false for the same five
  - `LegacyLoreText.isVeteranBox(boxedHeader("VETERAN"))` is true (no tier is needed)
  - `LegacyLoreText.isVeteranBox(boxedHeader("EPIC") + " " + boxedHeader("TOTEMS"))` is false (another collection)
  - `LegacyLoreText.isVeteranBox("VETERAN")` is false (plain text is not a box)
  - `LegacyLoreText.isVeteranBox(null)` is false
- **`decodeRibbonLabel_readsTheLetterGlyphsAndDropsTheRest`**: The ribbon letter glyphs U+E030 to U+E049 decode to A to Z; the caps, kerns, plain text, null and the black overlay letters decode to nothing.
  - `LegacyLoreText.decodeRibbonLabel(CAPTURED_VINTAGE_RIBBON)` equals "VINTAGE"
  - `LegacyLoreText.decodeRibbonLabel(ribbon("LEGACY"))` equals "LEGACY"
  - `LegacyLoreText.decodeRibbonLabel("Vintage")` equals ""
  - `LegacyLoreText.decodeRibbonLabel(null)` equals ""
  - `LegacyLoreText.decodeRibbonLabel("U+E030 x U+E049")` equals "AZ" (the two ends of the range)
  - `LegacyLoreText.decodeRibbonLabel("U+E015 U+E008")` equals "" (the black default-font overlay letters)
- **`vintageRibbon_isRecognisedAndNothingElseIs`**: The dumped VINTAGE ribbon and a built one are recognised; a longer word, another word, plain text, the empty string and null are not.
  - `LegacyLoreText.isVintageRibbon(CAPTURED_VINTAGE_RIBBON)` is true
  - `LegacyLoreText.isVintageRibbon(ribbon("VINTAGE"))` is true
  - `LegacyLoreText.isVintageRibbon(ribbon("VINTAGES"))` is false (the whole word only)
  - `LegacyLoreText.isVintageRibbon(ribbon("LEGACY"))` is false
  - `LegacyLoreText.isVintageRibbon("VINTAGE")` is false (plain text is not a ribbon)
  - `LegacyLoreText.isVintageRibbon("")` is false
  - `LegacyLoreText.isVintageRibbon(null)` is false
- **`betaLevelLine_stillRequiresTheAnchorAndANumber`**: The modern "Combat Lv. Min: 65", a non-numeric level, trailing text and null are not beta level lines.
  - `LegacyLoreText.isBetaLevelLine("Combat Lv. Min: 65")` is false (the pattern is anchored at `Lv`)
  - `LegacyLoreText.isBetaLevelLine("Lv. Min: high")` is false
  - `LegacyLoreText.isBetaLevelLine("Lv. Min: 26 extra")` is false
  - `LegacyLoreText.isBetaLevelLine(null)` is false

### `LegacyTooltipRendererTest`

Test: [`LegacyTooltipRendererTest.java`](../src/test/java/org/wynnvets/items/LegacyTooltipRendererTest.java) · Subject: [`LegacyTooltipRenderer`](../src/client/java/org/wynnvets/items/LegacyTooltipRenderer.java)

`LegacyTooltipRenderer` strips the percentage suffix Wynntils or wynnmod appends to an item's name before matching the name against `definitions.yml`. The suite pins the package-private `stripPercentSuffix` on each form the two mods write. Rewriting a tooltip needs the hovered stack and the config, and is not tested; the class's static fields are three compiled patterns, so loading it builds no Minecraft object.

- **`eachSuffixWynntilsOrWynnmodWritesIsStripped`**: Wynntils writes ` [61.7%]`, and ` [~61.7%]` for an estimate (since 4.2.9); wynnmod writes `[16,6%]` and the like in the system locale.
  - `stripPercentSuffix("Sword [61.7%]")` equals `"Sword"`.
  - `stripPercentSuffix("Sword [16,6%]")` equals `"Sword"` (a comma for the decimal point).
  - `stripPercentSuffix("Sword [~61.7%]")` equals `"Sword"` (Wynntils' estimate).
  - `stripPercentSuffix("Sword [100%]")` equals `"Sword"` (no decimal part).
  - `stripPercentSuffix("Sword[" + U+0661 U+0666 U+066B U+0666 + "%]")` equals `"Sword"`: Arabic-Indic digits around the Arabic decimal separator, as wynnmod writes them in an Arabic locale.

### `ScreenshotLatchTest`

Test: [`ScreenshotLatchTest.java`](../src/test/java/org/wynnvets/items/ScreenshotLatchTest.java) · Subject: [`ScreenshotLatch`](../src/client/java/org/wynnvets/items/ScreenshotLatch.java)

`ScreenshotLatch` remembers a press of Wynntils' item-screenshot key until the next tooltip pass consumes it. The suite pins the three rules that stop a stale press firing on an unrelated tooltip: a press is consumed exactly once, it is live for `LIFETIME_MS` (1000 ms) after the press and no longer, and a consume past that window still clears it. Time is the `nowMs` parameter, so no test sleeps. The tests use a base time `T0` of 5000.

- **`aFreshLatchIsNotArmed`**: A latch nobody pressed does not report a press.
  - `new ScreenshotLatch().consume(T0)` is false.
- **`aPressIsConsumedExactlyOnce`**: One press is reported once, then the latch is empty.
  - `consume(T0 + 10)` is true after `press(T0)`.
  - `consume(T0 + 20)` is false straight after.
- **`aPressIsStillLiveAtTheEndOfItsLifetime`**: A consume exactly `LIFETIME_MS` after the press still counts.
  - `consume(T0 + LIFETIME_MS)` is true after `press(T0)`.
- **`aPressPastItsLifetimeIsDroppedAndNeverFiresLater`**: A consume one millisecond past the lifetime reports nothing and clears the press.
  - `consume(T0 + LIFETIME_MS + 1)` is false after `press(T0)`.
  - `consume(T0 + LIFETIME_MS + 2)` is false afterwards (the stale press was cleared, not kept).
- **`aSecondPressRestartsTheLifetime`**: A press 900 ms after the first starts a fresh window.
  - `consume(T0 + 900 + LIFETIME_MS)` is true after `press(T0)` then `press(T0 + 900)`, a time that is past the first press's lifetime.
- **`aPressAfterAnExpiredOneArmsAgain`**: After a press has expired and been dropped, a new press works.
  - `consume(T0 + 5000)` is false after `press(T0)`.
  - `consume(T0 + 6100)` is true after then `press(T0 + 6000)`.

## `org.wynnvets.laurels`

### `LaurelCommandsTest`

Test: [`LaurelCommandsTest.java`](../src/test/java/org/wynnvets/laurels/LaurelCommandsTest.java) · Subject: [`LaurelCommands`](../src/client/java/org/wynnvets/laurels/LaurelCommands.java)

`LaurelCommands` is `/wv laurels`. The suite pins its pure parts: which steps `update` runs for the server's `collect` list, how `runSteps` chains them, the fields of the frames it sends, and the chat lines an ack becomes. The command tree and the network send are not exercised. `runSteps` ends in `DistributeRuns.finished()`, which returns at once when no run is active, so the chain is mostly run on its own; one case runs it inside a real `DistributeRuns.submit`. `ack(json)` parses an ack object, `texts(lines)` reads a lines list as strings and `assertColour` compares a line's colour with a `ChatFormatting`. Two steps (`XP_STEP` and `STREAK_STEP`, with an empty body) stand in for `LaurelCommands.STEPS`, and `recordingStep(ran, name, handsBack)` builds a step that appends its name to `ran` and calls `next` only when `handsBack` is true.

- **`beforeTheFirstFetchEveryStepRuns`**: A `null` `collect` keeps every step.
  - `selectSteps(steps, null)` equals `steps` (`[XP_STEP, STREAK_STEP]`).
- **`anEmptyCollectListSelectsNothing`**: An empty `collect` selects no step.
  - `selectSteps([XP_STEP, STREAK_STEP], {})` equals an empty list.
- **`onlyTheStepsTheServerAsksForRunInTheirOwnOrder`**: A step is kept when its metric is in `collect`, in the order the steps were given.
  - `selectSteps([XP_STEP, STREAK_STEP], {STREAK})` equals `[STREAK_STEP]`.
  - `selectSteps([XP_STEP, STREAK_STEP], {STREAK, XP, RETURN})` equals `[XP_STEP, STREAK_STEP]`.
- **`stepsRunInOrderEachHandingBackToTheNext`**: Each step that calls `next` starts the one after it.
  - `ran` equals `[first, second]` after `runSteps([first, second], 0)`, where both steps hand back.
- **`aStepThatNeverHandsBackStopsTheStepsAfterIt`**: A step that does not call `next` ends the chain there.
  - `ran` equals `[first]` after `runSteps([first, second], 0)`, where `first` never hands back.
- **`theLastStepEndsTheRunSoTheNextRunStartsAtOnce`**: Running off the last step calls `DistributeRuns.finished()`, so the gate is free for the next run.
  - After `submit("laurels update", runSteps([step], 0))` and then a second `submit` that records `next run` and finishes, `ran` equals `[step, next run]`. Without the `finished()` call the second run would queue instead.
- **`aReturnFrameNamesThePlaceAndThePlayer`**: The `return` fields carry the metric, then one entry.
  - `returnFields(2, "Steve").toString()` equals `{"metric":"return","entries":[{"place":2,"name":"Steve"}]}`.
- **`aClearFrameCarriesOnlyTheMetricAndTheFlag`**: The clear fields are the metric and `clear: true`.
  - `returnClearFields().toString()` equals `{"metric":"return","clear":true}`.
- **`aStreakFrameCarriesTheEntriesItWasGiven`**: The streak fields hold the entries array.
  - `streakFields(new JsonArray()).toString()` equals `{"metric":"streak","entries":[]}`.
- **`anAckWithAnUnknownOutcomeIsRedAndSaysItIsSafeToRunAgain`**: An `outcome_unknown` ack is red and never reaches the ok lines.
  - `texts(ackLines(ack, …))` equals `[[laurels] Outcome unknown (no reply) - it is safe to run it again.]`, for `{"outcome_unknown":"no reply","status":"error"}` and an ok-lines function that throws `AssertionError`.
  - The line's colour is RED.
- **`anErrorAckIsRedWithTheServersDetail`**: An error ack prints its detail in red.
  - `texts(ackLines(ack, …))` equals `[[laurels] failed: laurels store write failed]`, for `{"status":"error","detail":"laurels store write failed"}` and an ok-lines function that throws `AssertionError`.
  - The line's colour is RED.
- **`anAckWithNoStatusIsAnUnknownError`**: An ack with no `status` is an error with the default detail.
  - `texts(ackLines(ack("{}"), …))` equals `[[laurels] failed: unknown error]`.
- **`anOkAckIsLeftToTheCallersLines`**: An ok ack is handed to the ok-lines function and its result returned.
  - `texts(ackLines(okAck, received -> [literal("seen " + (received == okAck))]))` equals `[seen true]`.
- **`aPlacedPlayerIsGreen`**: A placed player is reported in green.
  - `texts(returnSetLines(1, "Steve", ack))` equals `[Steve is #1 on the return podium.]`, for `{"status":"ok","accepted":1,"unresolved":[]}`.
  - The line's colour is GREEN.
- **`aNameTheServerCouldNotResolveIsRedNotFound`**: `accepted: 0` is a red not-found line.
  - `texts(returnSetLines(3, "Nobody", ack))` equals `[No player named Nobody was found.]`, for `{"status":"ok","accepted":0,"unresolved":["Nobody"]}`.
  - The line's colour is RED.
- **`aClearedPodiumIsGreen`**: A clear is reported in green.
  - `texts(returnClearLines(ack))` equals `[Return podium cleared.]`.
  - The line's colour is GREEN.

### `LaurelMetricTest`

Test: [`LaurelMetricTest.java`](../src/test/java/org/wynnvets/laurels/LaurelMetricTest.java) · Subject: [`LaurelMetric`](../src/client/java/org/wynnvets/laurels/LaurelMetric.java)

`LaurelMetric` pairs each vets metric with the name the server calls it and the column of `laurels.png` that draws it. A change to either side breaks the other without failing the laurels fetch (a renamed metric is refused in a `laurels_set` frame, and a renamed `xp` or `graids` makes `/wv list` 404; a moved column fails nothing), so the suite pins both as literals rather than deriving them from the enum, plus the lookup by wire name.

- **`eachMetricHasTheServersNameAndItsSheetColumn`**: The four metrics have the server's names and columns 0 to 3.
  - `wireName()` and `column()` equal `"xp"` and 0 for `XP`, `"graids"` and 1 for `GRAIDS`, `"streak"` and 2 for `STREAK`, `"return"` and 3 for `RETURN`.
- **`columnsAreDistinct`**: No two metrics share a column.
  - The number of distinct `column()` values equals `LaurelMetric.values().length`.
- **`fromWireRoundTripsEveryMetric`**: Each metric is found by its own wire name.
  - `LaurelMetric.fromWire(metric.wireName())` equals `metric`, for every metric.
- **`fromWireIsNullForAnythingElse`**: Only an exact wire name matches.
  - `fromWire` is null for `null`, `""`, `"kills"`, `"XP"` and `" xp"`.

### `StreakCrawlTest`

Test: [`StreakCrawlTest.java`](../src/test/java/org/wynnvets/laurels/StreakCrawlTest.java) · Subject: [`StreakCrawl`](../src/client/java/org/wynnvets/laurels/StreakCrawl.java)

`StreakCrawl` reads each Members tile's `- Streak: N` lore line and uploads the numbers. The suite pins the pure parts: `parseStreak` (what counts as the line), `streakEntries` (the frame's entries, and the names left out because the server refuses a frame over a name that is not a username), `invalidNamesLine` (the yellow line naming those) and `okLines` (the chat lines for the server's ack). The walk itself (`run`) drives the Members menu and is not exercised. `tile(name, lore…)` builds a `MemberEntry`, `ack(json)` parses an ack, and `texts` and `assertColour` are as in `LaurelCommandsTest`.

- **`theStreakLineOfATypicalTileIsRead`**: The streak line is found among the other lore lines.
  - `parseStreak` equals `OptionalInt.of(76)` for `Rank: Chief`, `Guild Objective:`, `- Gather Ores: 200/200`, `- Streak: 76`.
- **`aLoneStreakLineIsRead`**: A streak line on its own is read; no objective header is needed.
  - `parseStreak(["- Streak: 3"])` equals `OptionalInt.of(3)`.
- **`aZeroStreakIsAStreak`**: A zero is a value, not a miss.
  - `parseStreak(["- Streak: 0"])` equals `OptionalInt.of(0)`.
- **`theFirstStreakLineWins`**: The first match is used.
  - `parseStreak(["- Streak: 5", "- Streak: 9"])` equals `OptionalInt.of(5)`.
- **`aTileWithoutAStreakLineHasNone`**: A tile with no streak line gives empty.
  - `parseStreak([])` equals `OptionalInt.empty()`.
  - `parseStreak(["Guild Objective:", "- Gather Ores: 200/200"])` equals `OptionalInt.empty()`.
- **`aStreakLineThatIsNotJustDigitsIsNotAStreak`**: The line is anchored and digits only.
  - `parseStreak` equals `OptionalInt.empty()` for `- Streak: `, `- Streak: many`, `- Streak: 7 weeks`, `- Streak: -2` and `Streak: 4`, each as a single line.
- **`aStreakTooBigForAnIntIsNone`**: A number that overflows an `int` gives empty rather than throwing.
  - `parseStreak(["- Streak: 99999999999"])` equals `OptionalInt.empty()`.
- **`entriesFollowTheMenuOrderAndSkipTilesWithoutAStreak`**: One `{name, streak}` per tile with a streak, in menu order.
  - `streakEntries([Alpha "- Streak: 4", Beta "Guild Objective:", Gamma "- Streak: 0"]).entries().toString()` equals `[{"name":"Alpha","streak":4},{"name":"Gamma","streak":0}]`.
- **`noTilesGiveNoEntries`**: Nothing to upload is an empty array.
  - `streakEntries([]).entries()` is empty.
  - `streakEntries([tile("Alpha")]).entries()` is empty.
- **`aNameTheServerWouldRefuseIsLeftOutAndReported`**: A tile with a streak but a name that is not 3 to 16 letters, digits or underscores is left out of the entries and listed in `invalidNames`.
  - `entries().toString()` equals `[{"name":"Alpha","streak":4},{"name":"Gamma","streak":5}]` and `invalidNames()` equals `[Ab, Bad-Name, Seventeen_chars_x]`, for tiles `Alpha`, `Ab` (too short), `Bad-Name` (a hyphen), `Seventeen_chars_x` (17 characters) and `Gamma`, each with a streak.
- **`theShortestAndLongestUsernamesAndUnderscoresAreKept`**: The length bounds are inclusive and `_` is allowed.
  - `entries().size()` equals 3 and `invalidNames()` is empty, for `Abc`, `Sixteen_chars_xx` (16 characters) and `_a_`.
- **`aTileWithoutAStreakIsNotReportedForItsName`**: Only a tile that would have been uploaded is reported.
  - `entries()` and `invalidNames()` are both empty for `Ab` with only `Guild Objective:` as lore.
- **`theNamesLeftOutAreListedInYellow`**: The left-out names follow a fixed label.
  - `invalidNamesLine([Ab, Bad-Name]).getString()` equals `Not uploaded (not a valid username): Ab, Bad-Name.`
  - The line's colour is YELLOW.
- **`onlyTheFirstTenNamesLeftOutAreListed`**: Past ten, the rest are counted, as for the unmatched names.
  - `invalidNamesLine` of twelve names `a` to `l` has text `Not uploaded (not a valid username): a, b, c, d, e, f, g, h, i, j and 2 more.`
- **`anUploadThatWasStoredAndShownIsOneGreenLine`**: A normal ack is the matched count in green.
  - `texts(okLines(ack))` equals `[Read objective streaks: 98 matched to members.]`, for `accepted` 98, no unresolved names, `replaced` and `active` true.
  - The line's colour is GREEN.
- **`membersTheServerDidNotMatchAreListedInYellow`**: Unmatched names follow in yellow.
  - `texts(okLines(ack))` equals `[Read objective streaks: 2 matched to members., Not matched to a member: Alpha, Beta.]`, for `unresolved` `["Alpha","Beta"]`.
  - Line 1's colour is YELLOW.
- **`onlyTheFirstTenUnmatchedNamesAreListed`**: Past ten, the rest are counted.
  - Line 1 of `texts(okLines(ack))` equals `Not matched to a member: a, b, c, d, e, f, g, h, i, j and 2 more.`, for twelve unresolved names `a` to `l`.
- **`anUploadTheServerDidNotStoreSaysSoInGray`**: `replaced: false` adds a gray note.
  - `texts(okLines(ack))` equals `[Read objective streaks: 10 matched to members., Too few members matched, so the server kept its previous streaks.]`, for `replaced` false.
  - Line 1's colour is GRAY.
- **`anUploadTheApiHasSupersededSaysItIsStoredButNotShown`**: `active: false` adds a gray note.
  - `texts(okLines(ack))` equals `[Read objective streaks: 98 matched to members., The server reads streaks from the Wynncraft API now, so this upload is stored but not shown.]`, for `replaced` true and `active` false.
  - Line 1's colour is GRAY.
- **`anAckMissingItsOptionalFieldsIsJustTheCount`**: Absent fields default quietly.
  - `texts(okLines(ack("{}")))` equals `[Read objective streaks: 0 matched to members.]`.

## `org.wynnvets.listeners`

### `PartyRosterListenerTest`

Test: [`PartyRosterListenerTest.java`](../src/test/java/org/wynnvets/listeners/PartyRosterListenerTest.java) · Subject: [`PartyRosterListener`](../src/client/java/org/wynnvets/listeners/PartyRosterListener.java)

`PartyRosterListener` captures the player's Wynncraft party and reports it to the anni backend as an `anni_party_observation` frame. The suite covers its pure, package-private gate `shouldSend(enabled, Snapshot, AnniSnapshot, stamp, now)`: a frame is sent only if the player has the report on (`enabled`, true in every test but `turnedOffSuppresses`), the anni stamp is within a window of plus or minus two hours of `now` (inclusive), which is the public `inActiveWindow(stamp, now)` that `AnniPartyReporter` also reads, and the snapshot's `organiser_usernames` share a name, ignoring case, with the party's leader or members. Time is injected as `now`; the anni snapshot is built through `AnniSnapshot.fromJson` with only `organiser_usernames` set, and `Snapshot` is the package-private party record with an `EMPTY` constant. It also pins the pure heartbeat delay `heartbeatDelayMs`; the scheduling itself has no seam and is verified in game.

- **`stampZeroSuppresses`**: A stamp of 0 (no anni announced) returns false even with a matching organiser.
  - `shouldSend(true, snap("Organiser", "M1"), anni, 0L, NOW)` is false, where `snap(...)` is a party led by `Organiser` with member `M1`, `anni` lists `Organiser` as its organiser, and `NOW` = `1_700_000_000L`; the stamp `0L` is far outside the window.
- **`stampThreeHoursInFutureSuppresses`**: A stamp 3 hours after `now` is outside the window and returns false.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW + 3h, NOW)` is false (the stamp is 3 h after `NOW`).
- **`stampThreeHoursInPastSuppresses`**: A stamp 3 hours before `now` is outside the window and returns false.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW - 3h, NOW)` is false (the stamp is 3 h before `NOW`).
- **`stampExactlyAtWindowEdgeAllowed`**: A stamp exactly 2 hours after `now` is still inside the window and returns true.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW + 2h, NOW)` is true (the stamp is exactly 2 h after `NOW`).
- **`stampInTrailingWindowAllowed`**: A stamp 30 minutes before `now` is inside the window and returns true.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW - 30m, NOW)` is true (the stamp is 30 min before `NOW`).
- **`turnedOffSuppresses`**: With everything else in order, the player's setting decides.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW, NOW)` is true, where `anni` lists `Organiser`.
  - `shouldSend(false, snap("Organiser", "M1"), anni, NOW, NOW)` is false.
- **`inActiveWindow_edgesAreInclusiveAndZeroIsNever`**: The window is `now` plus or minus two hours with both edges inclusive, and a stamp of 0 is never inside it.
  - `PartyRosterListener.inActiveWindow(stamp, NOW)` is true for `stamp` = `NOW` and for `NOW + 2h`.
  - `inActiveWindow(NOW + 2h + 1, NOW)` is false.
  - `inActiveWindow(NOW - 2h, NOW)` is true.
  - `inActiveWindow(NOW - 2h - 1, NOW)` is false.
  - `inActiveWindow(0L, NOW)` is false.
  - `inActiveWindow(0L, 0L)` is false (no stamp, even when `now` is also 0).
- **`nullSnapshotSuppresses`**: A null `AnniSnapshot` returns false even with an in-window stamp.
  - `shouldSend(true, snap("Organiser", "M1"), null, NOW + 1h, NOW)` is false (the `AnniSnapshot` is null).
- **`emptyOrganisersSuppresses`**: A snapshot whose `organiser_usernames` array is empty returns false.
  - `shouldSend(true, snap("Organiser", "M1"), anni, NOW + 1h, NOW)` is false, where `anni` has an empty `organiser_usernames` list.
- **`leaderMatchSends`**: When the party leader is one of the organisers, the gate returns true.
  - `shouldSend(true, snap("Organiser", "M1", "M2"), anni, NOW + 1h, NOW)` is true, where `anni` lists `Organiser` and `OtherLead` (the leader matches).
- **`memberMatchSends`**: When a non-leader party member is an organiser, the gate returns true.
  - `shouldSend(true, snap("RandomLead", "Organiser", "M2"), anni, NOW + 1h, NOW)` is true, where `anni` lists `Organiser` (a member matches).
- **`noOrganiserInPartySuppresses`**: A party with no leader or member in the organiser list returns false.
  - `shouldSend(true, snap("RandomLead", "M1", "M2"), anni, NOW + 1h, NOW)` is false, where `anni` lists `Organiser` and `OtherLead` (neither the leader nor any member matches).
- **`leaderMatchIsCaseInsensitive`**: Leader "organiser" matches organiser "ORGANISER".
  - `shouldSend(true, snap("organiser", "M1"), anni, NOW + 1h, NOW)` is true, where `anni` lists `ORGANISER`.
- **`memberMatchIsCaseInsensitive`**: Member "ORGANISER" matches organiser "organiser".
  - `shouldSend(true, snap("RandomLead", "ORGANISER"), anni, NOW + 1h, NOW)` is true, where `anni` lists `organiser`.
- **`emptyNamesDoNotFalseMatchEmptyOrganiser`**: A party whose leader and members are all empty strings does not match an organiser list containing an empty string, so the result is false.
  - `shouldSend(true, snap("", "", ""), anni, NOW + 1h, NOW)` is false, where `anni` lists `""` and `Organiser`.
- **`emptySnapshotPartyWithOrganisersSuppresses`**: `Snapshot.EMPTY` (no party) returns false even with an in-window stamp and a non-empty organiser list.
  - `shouldSend(true, Snapshot.EMPTY, anni, NOW + 1h, NOW)` is false, where `anni` lists `Organiser`.
- **`heartbeatDelay_isThirtySecondsWhenTheGatePassedAndNoneWhenSuppressed`**: The heartbeat re-arms 30 s after a flush that passed the gate and not at all after a suppressed one, which is how heartbeats stop by themselves.
  - `heartbeatDelayMs(true)` equals 30000.
  - `heartbeatDelayMs(false)` equals -1.

### `RankChangeListenerTest`

Test: [`RankChangeListenerTest.java`](../src/test/java/org/wynnvets/listeners/RankChangeListenerTest.java) · Subject: [`RankChangeListener`](../src/client/java/org/wynnvets/listeners/RankChangeListener.java)

`RankChangeListener` watches guild rank-change chat messages and forwards alerts for them. The suite covers two package-private pieces: `classify(fromRank, toRank)`, which labels a change as `kick`, `ban`, `mote` or nothing, and the duplicate-suppression helpers `wasRecent`, `recordRecent` and `prune`, which keep a bounded, expiring set of recent fingerprints (30-second TTL, 50 entries). `prune` takes `now` as a parameter so expiry is tested without sleeping, and an `@AfterEach` calls the test-only `clearForTesting()` to reset the shared dedup state.

- **`recruitToRecruitIsKick`**: `classify("Recruit", "Recruit")` returns "kick".
  - `RankChangeListener.classify("Recruit", "Recruit")` equals `"kick"`.
- **`recruiterToRecruitIsBan`**: `classify("Recruiter", "Recruit")` returns "ban", since any non-Recruit demotion to Recruit is treated as a ban request.
  - `RankChangeListener.classify("Recruiter", "Recruit")` equals `"ban"`.
- **`captainToRecruitIsBan`**: `classify("Captain", "Recruit")` returns "ban".
  - `RankChangeListener.classify("Captain", "Recruit")` equals `"ban"`.
- **`captainToCaptainIsMote`**: A same-rank, non-Recruit change (`Captain` to `Captain`) returns "mote".
  - `RankChangeListener.classify("Captain", "Captain")` equals `"mote"`.
- **`recruitToRecruiterReturnsNull`**: A real promotion away from Recruit matches no rule and returns null.
  - `RankChangeListener.classify("Recruit", "Recruiter")` is null.
- **`wasRecent_neverSeen_returnsFalse`**: A fingerprint that was never recorded is not reported as recent.
  - `RankChangeListener.wasRecent("captain", "metrafish", "Captain", "Captain")` is false with nothing recorded (the dedup state is cleared after each test).
- **`recordRecent_thenWasRecent_returnsTrue`**: After `recordRecent` on a four-field fingerprint, `wasRecent` with the same fields returns true.
  - `wasRecent("captain", "metrafish", "Captain", "Captain")` is true after `recordRecent` with the same four arguments.
- **`wasRecent_distinguishesByActor`**: After recording actor "captain", a lookup with actor "OTHER" and the same other fields returns false.
  - `wasRecent("OTHER", "metrafish", "Captain", "Captain")` is false after `recordRecent("captain", "metrafish", "Captain", "Captain")` (only the first argument differs).
- **`prune_removesEntriesPastTtl`**: An entry is recent, then `prune` called with `now` set 31 seconds ahead (past the 30-second TTL) removes it.
  - `wasRecent("captain", "metrafish", "Captain", "Captain")` is true after `recordRecent` with those arguments.
  - `wasRecent("captain", "metrafish", "Captain", "Captain")` is false after `prune(now)` with `now` = `System.currentTimeMillis()` + 30 s (the TTL) + 1 s.
- **`recordRecent_atCapacity_evictsOldest`**: After recording 50 distinct fingerprints and one more, the first one is evicted, the newest and a middle entry remain recent.
  - `wasRecent("a0", "t", "Captain", "Captain")` is true after 50 `recordRecent` calls for `"a0"` through `"a49"` (the other three arguments are `"t"`, `"Captain"`, `"Captain"`); the cap is 50.
  - `wasRecent("a0", "t", "Captain", "Captain")` is false after a 51st `recordRecent("a50", "t", "Captain", "Captain")` (the oldest entry is evicted).
  - `wasRecent("a50", "t", "Captain", "Captain")` is true after that 51st record.
  - `wasRecent("a25", "t", "Captain", "Captain")` is true after that 51st record (a mid-deque entry is kept).

### `UrlWrapJoinerTest`

Test: [`UrlWrapJoinerTest.java`](../src/test/java/org/wynnvets/listeners/UrlWrapJoinerTest.java) · Subject: [`UrlWrapJoiner`](../src/client/java/org/wynnvets/listeners/UrlWrapJoiner.java)

`UrlWrapJoiner.join(rawPlain, messageContent)` joins a URL that Wynncraft hard-broke across chat lines, reading the raw line (before Wynntils' unwrap folds each newline and its prefix into one space) and gluing the fragments in the unwrapped message. The suite replays the three captures from an in-game session (a URL broken in place across three lines; a word wrap that kept its trailing space; a word wrap that dropped it), then pins the rules on synthetic lines: a break is hard only with no space before the newline and a non-space start on the next line, a chain continues only while a fragment fills its line, only the first occurrence is joined, and a chain the unwrapped text does not hold changes nothing. Every glyph-art code point is a unicode escape (surrogate pairs for supplementary ones). `HEAD_FIRST` and `HEAD_CONT` are the first-line and continuation-line headers, `WRAP` the continuation prefix (U+CFFFC, U+E001, U+D0006, then a space), `URL` is `https://anni.wynnvets.org/`, and `a(n)` is `n` letters `a`. Each capture's unwrapped message is the literal text the debug log recorded.

- **`aUrlBrokenInPlaceAcrossThreeLinesIsJoined`**: The capture where Wynncraft broke the URL mid-token, with no space at either break, comes back as one URL followed by the word.
  - `join(raw, unwrapped)` equals `"a " + URL + a(74) + " Then"`, where `raw` is `HEAD_FIRST + "Wenweia: a " + URL + a(12)`, a newline, `WRAP + a(51)`, a newline, `WRAP + a(11) + " Then"`, and `unwrapped` is the logged `"a https://anni.wynnvets.org/"` + 12 `a`s, a space, 51 `a`s, a space, 11 `a`s and `" Then"` (74 is 12 + 51 + 11).
- **`aWordWrapThatKeptItsTrailingSpaceLeavesTheUrlAndTheWordAfterItAlone`**: A line that ends in `padding ` before the newline and whose next line holds the whole URL and `Then more` is not a hard break, so `Then` stays apart from the URL.
  - `join(raw, unwrapped)` equals `unwrapped`, where `unwrapped` is the logged `"padding padding padding padding  https://anni.wynnvets.org/me Then more"` (two spaces: the kept one and the unwrap's).
- **`aWordWrapThatDroppedItsTrailingSpaceLeavesTheUrlAndTheWordAfterItAlone`**: The same text wrapped without trailing spaces (the URL mid-line, `Then` ending a line) is left alone.
  - `join(raw, unwrapped)` equals `unwrapped`, where `unwrapped` is the logged text: `padding ` eight times, then `https://anni.wynnvets.org/me Then more`.
- **`noUrlIsUntouched`**: A line with a newline but no URL returns the same instance.
  - `join(raw, "hello there world")` is the same instance as its second argument.
- **`noNewlineIsUntouched`**: A line with a URL but no newline returns the same instance.
  - `join(raw, "see " + URL + "path Then more")` is the same instance as its second argument.
- **`aUrlThatEndsTheMessageIsJoined`**: A URL whose last fragment ends the message is joined.
  - `join(raw, "go " + URL + "aaaa bbbb")` equals `"go " + URL + "aaaabbbb"`, where `raw` breaks `aaaa` from `bbbb` with a newline and `WRAP`.
- **`aUrlGluedToPunctuationIsJoined`**: A URL glued to a parenthesis, so the token does not start with the scheme, is still joined.
  - `join(raw, "see (" + URL + "aaaa bbbb)")` equals `"see (" + URL + "aaaabbbb)"`, where `raw` breaks `(` + `URL` + `aaaa` from `bbbb)` with a newline and `WRAP`.
- **`aBracketedUrlThatClosesOnItsLineIsComplete`**: A `(URL)` that ends a line before a word wrap that dropped its space is not a chain start, so the next word stays apart.
  - `join(raw, "see (" + URL + "me) Then more")` returns its second argument (same instance).
- **`twoBrokenUrlsAreEachJoined`**: Two URLs each broken in place are both joined, and the text between them is kept.
  - `join(raw, URL + "xx yy and https://b.org/zz ww")` equals `URL + "xxyy and https://b.org/zzww"`.
- **`aChainStopsAtAFragmentThatDoesNotFillItsLine`**: A fragment that shares its line with a word ends the chain, so the next break is a word wrap.
  - `join(raw, URL + "x y z w")` equals `URL + "xy z w"`, where `raw` breaks after `x` and after `y z`.
- **`aFragmentThatFillsItsLineContinuesTheChain`**: A fragment that is the whole of its line lets the chain continue across the next break.
  - `join(raw, URL + "x yy zz")` equals `URL + "xyyzz"`.
- **`aNextLineThatStartsWithASpaceIsNotAHardBreak`**: A newline after a URL, followed by a continuation line that starts with an extra space, is not a hard break.
  - `join(raw, URL + "x  y")` equals `URL + "x  y"`.
- **`aChainTheUnwrappedTextDoesNotHoldLeavesItAlone`**: If the unwrapped text does not contain the chain's spaced form, the text comes back unchanged.
  - `join(raw, "something else entirely")` is the same instance as its second argument.
- **`onlyTheFirstOccurrenceOfAChainIsJoined`**: When the spaced form occurs twice, only the first is glued.
  - `join(raw, URL + "x y " + URL + "x y")` equals `URL + "xy " + URL + "x y"`.
- **`nullInputsPassThrough`**: A null raw line returns the message; a null message returns null.
  - `join(null, "text")` equals `"text"`.
  - `join(raw, null)` is null.

### `WynntilsEventListenerTest`

Test: [`WynntilsEventListenerTest.java`](../src/test/java/org/wynnvets/listeners/WynntilsEventListenerTest.java) · Subject: [`WynntilsEventListener`](../src/client/java/org/wynnvets/listeners/WynntilsEventListener.java)

`onGuildChat` relays each native guild line once: `recordSentFingerprint` remembers what a sender said and `wasSentRecently` asks whether the next line is a second copy of it. A line it wrongly matches is not relayed to Discord. The two are package-private. Their state is static, so each test has a sender of its own.

- **`aCopyThatDiffersInWrappingIsNotSentAgain`**: A copy with a line break and U+E001 in it matches, whatever the case of the sender's name, and the same words from another sender do not.
- **`twoSpoilersFromOneSenderAreTwoLines`**: After `||boss is at X||`, `||omw||` from the same sender does not match and the first spoiler does.
- **`theLineAfterAnItemShareIsItsOwn`**: After an item share alone, plain text and another item from the same sender do not match, and the same item does.

## `org.wynnvets.logging`

### `VetsLoggerTest`

Test: [`VetsLoggerTest.java`](../src/test/java/org/wynnvets/logging/VetsLoggerTest.java) · Subject: [`VetsLogger`](../src/main/java/org/wynnvets/logging/VetsLogger.java)

`VetsLogger` is the mod's central logger, with a debug level that is off until switched on (by `/wv debug true`, or by `VetsmodClient` from the stored config). The suite pins only that the debug flag starts off, so a player gets no debug lines unless something turns them on. An `@AfterEach` resets the flag to false so the static state does not leak between tests.

- **`defaultIsFalse`**: `isDebugEnabled()` is false when nothing has enabled it.
  - `VetsLogger.isDebugEnabled()` is false on a fresh state (the `@AfterEach` resets the flag to false).

## `org.wynnvets.mwe.anni`

### `AnniPartyReporterTest`

Test: [`AnniPartyReporterTest.java`](../src/test/java/org/wynnvets/mwe/anni/AnniPartyReporterTest.java) · Subject: [`AnniPartyReporter`](../src/client/java/org/wynnvets/mwe/anni/AnniPartyReporter.java)

`AnniPartyReporter` listens to anni snapshot updates and asks `PartyRosterListener` to recapture the party. The suite covers its pure, package-private decision `shouldRecapture(prev, next, wasInWindow, nowInWindow)`: it is true when the case-folded organiser set changed in any direction, or when the anni window opened (`wasInWindow` false and `nowInWindow` true), and false otherwise, so the window closing and updates that change neither recapture nothing. The sets are `NONE` (empty) and `ORGANISER` (`organiser`), compared as sets.

- **`setChangeRecapturesInAnyDirection`**: Empty to non-empty, a replaced organiser, an added organiser and non-empty back to empty each recapture while outside the window.
  - `AnniPartyReporter.shouldRecapture(NONE, ORGANISER, false, false)` is true.
  - `shouldRecapture(ORGANISER, Set.of("other"), false, false)` is true.
  - `shouldRecapture(ORGANISER, Set.of("organiser", "other"), false, false)` is true.
  - `shouldRecapture(ORGANISER, NONE, false, false)` is true.
- **`setChangeRecapturesInsideTheWindowToo`**: A set change recaptures when the window was already open.
  - `shouldRecapture(NONE, ORGANISER, true, true)` is true.
  - `shouldRecapture(ORGANISER, NONE, true, true)` is true.
- **`windowOpeningRecapturesWithAnUnchangedSet`**: The window opening recaptures even when the set did not change, whether it is empty or not.
  - `shouldRecapture(ORGANISER, ORGANISER, false, true)` is true.
  - `shouldRecapture(NONE, NONE, false, true)` is true.
- **`unchangedSetWithoutAnOpeningRecapturesNothing`**: An unchanged set recaptures nothing while the window stays closed, stays open, or closes.
  - `shouldRecapture(ORGANISER, ORGANISER, false, false)` is false.
  - `shouldRecapture(ORGANISER, ORGANISER, true, true)` is false.
  - `shouldRecapture(ORGANISER, ORGANISER, true, false)` is false.
  - `shouldRecapture(NONE, NONE, false, false)` is false.
- **`windowClosingWithAChangedSetStillRecaptures`**: A set change recaptures on the update where the window closes.
  - `shouldRecapture(ORGANISER, NONE, true, false)` is true.

## `org.wynnvets.mwe.anni.aggressive`

### `GhostsPromptHandlerTest`

Test: [`GhostsPromptHandlerTest.java`](../src/test/java/org/wynnvets/mwe/anni/aggressive/GhostsPromptHandlerTest.java) · Subject: [`GhostsPromptHandler`](../src/client/java/org/wynnvets/mwe/anni/aggressive/GhostsPromptHandler.java)

`GhostsPromptHandler` prints a clickable "/toggle ghosts none" suggestion when the player enters the anni zone while aggressive mode is active. The suite covers only its pure leaf `promptLead(stamp, now)`, the prompt's opening words, and pins that they say the anni is starting soon before the stamp, and underway from it on, since the aggressive gate's hot window runs past the start. An unknown stamp (0) says starting soon. All cases use `STAMP` = 1 800 000 000 (epoch seconds).

- **`beforeTheStampTheAnniIsStartingSoon`**: 10 minutes before the stamp, and 1 second before it, the lead is "Anni starting soon - ".
  - `promptLead(STAMP, STAMP - 600)` equals `"Anni starting soon - "`.
  - `promptLead(STAMP, STAMP - 1)` equals `"Anni starting soon - "`.
- **`fromTheStampOnTheAnniIsUnderway`**: At the stamp and 20 minutes after it, the lead is "Anni underway - ".
  - `promptLead(STAMP, STAMP)` equals `"Anni underway - "`.
  - `promptLead(STAMP, STAMP + 1200)` equals `"Anni underway - "`.
- **`anUnknownStampSaysStartingSoon`**: With no stamp (0), the lead is "Anni starting soon - ".
  - `promptLead(0L, STAMP)` equals `"Anni starting soon - "`.

## `org.wynnvets.mwe.anni.bossbar`

### `VetsBossBarContentBuilderTest`

Test: [`VetsBossBarContentBuilderTest.java`](../src/test/java/org/wynnvets/mwe/anni/bossbar/VetsBossBarContentBuilderTest.java) · Subject: [`VetsBossBarContentBuilder`](../src/client/java/org/wynnvets/mwe/anni/bossbar/VetsBossBarContentBuilder.java)

`VetsBossBarContentBuilder` builds the synthetic anni boss bar's text. The suite pins the seeking variant's RSVP chip for each notice the server can send, in both of its spellings (`rsvp.notice`'s bare `hard` / `soft` and `attendance.notice_effective`'s raw enum value), with its colour; the won't-be-assigned line that replaces the chip; and the assigned variant's all-TBD bar for a player registered for a specific role but not yet placed. Every test calls the public `build(snapshot, 4800, 0, 0)`: 80 minutes out, so the countdown gate short-circuits before `AnniZone.isInZone` and that class never loads. Snapshots are parsed from inline JSON with `AnniSnapshot.fromJson`; a chip's colour is read from the seeking line's sibling that reads the chip's label, and every chip is checked to be bold.

- **`aHardRsvpIsAquaInBothSpellings`**: A hard RSVP shows `HrdRSVP` in aqua whether it arrives as `rsvp.notice` `hard` or as `attendance.notice_effective` `rsvp_hard`.
  - for each of `{"rsvp":{"notice":"hard"}}` and `{"attendance":{"notice_effective":"rsvp_hard"}}`: `build(...).getString()` equals `"anni.wynnvets.org (80mins) | HrdRSVP for FILL"`, and the `HrdRSVP` sibling's colour is `TextColor.fromLegacyFormat(AQUA)`.
- **`aSoftRsvpIsGreenInBothSpellings`**: A soft RSVP shows `SftRSVP` in green in both spellings.
  - for each of `{"rsvp":{"notice":"soft"}}` and `{"attendance":{"notice_effective":"rsvp_soft"}}`: the text equals `"anni.wynnvets.org (80mins) | SftRSVP for FILL"`, and the chip is green.
- **`walkInsAreYellowOnTimeAndRedLate`**: `attend_early` shows `NotRSVP` in yellow and `attend_late` shows `NotRSVP` in red.
  - `{"attendance":{"notice_effective":"attend_early"}}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"` with a yellow chip.
  - `{"attendance":{"notice_effective":"attend_late"}}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"` with a red chip.
- **`noNoticeFromEitherBlockReadsAsNoRsvp`**: An empty snapshot shows `NotRSVP` in gray.
  - `{}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"` with a gray chip.
- **`aRevokedRsvpFallsBackToTheAttendanceNotice`**: A revoked hard RSVP is ignored in favour of the attendance notice.
  - `{"rsvp":{"notice":"hard","revoked":true},"attendance":{"notice_effective":"attend_late"}}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"` with a red chip.
- **`anUnknownNoticePassesThroughUpperCasedInGray`**: A notice no arm knows is shown upper-cased in gray.
  - `{"attendance":{"notice_effective":"walk_in"}}` gives `"anni.wynnvets.org (80mins) | WALK_IN for FILL"` with a gray chip.
- **`anUnassignedWalkInStillSeesTheChip`**: A player on the `unassigned` board state (which is also how vets-anni sends a volunteer to sit out) still sees the chip.
  - `{"board":{"state":"unassigned"},"attendance":{"notice_effective":"attend_early"}}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"` with a yellow chip.
- **`aWontAssignPlayerGetsTheShortLineWithNoReasonAndNoChip`**: On `wont_assign` with a reason, the bar shows the short line, with no reason and no chip, even with a hard RSVP.
  - `{"board":{"state":"wont_assign","wont_reason":"Sitting out"},"rsvp":{"notice":"hard"}}` gives `"anni.wynnvets.org: You won't be assigned"`.
- **`wontAssignWithNoReasonReadsTheSame`**: On `wont_assign` with no reason, the line is the same.
  - `{"board":{"state":"wont_assign"}}` gives `"anni.wynnvets.org: You won't be assigned"`.
- **`aSpecificRoleNotYetPlacedShowsTheAssignedVariantAllTbd`**: A TANK registration with an empty board takes the assigned variant and shows TBD for all three chips.
  - `{"registration":{"roles":[{"role":"TANK"}]},"rsvp":{"notice":"hard"}}` gives `"anni.wynnvets.org: Role: TBD | Party TBD | World: TBD"`.
  - that text does not contain `"HrdRSVP"`: no seeking line, so no chip.
- **`aFillRegistrationStaysOnTheSeekingLine`**: A FILL registration does not count as a committed slot, so the seeking line shows.
  - `{"registration":{"roles":[{"role":"FILL"}]}}` gives `"anni.wynnvets.org (80mins) | NotRSVP for FILL"`.
- **`oneMinuteIsSingularAndAnyOtherCountPlural`**: The minutes unit reads `min` for one minute and `mins` otherwise.
  - `minutesUnit(1)` equals `"min"`; `minutesUnit(2)` and `minutesUnit(80)` equal `"mins"`.

## `org.wynnvets.mwe.anni.command`

### `AnniRsvpCommandTest`

Test: [`AnniRsvpCommandTest.java`](../src/test/java/org/wynnvets/mwe/anni/command/AnniRsvpCommandTest.java) · Subject: [`AnniRsvpCommand`](../src/client/java/org/wynnvets/mwe/anni/command/AnniRsvpCommand.java)

`AnniRsvpCommand.successComponent(notice, ack)` builds the line `/wv anni rsvp` prints on an ok ack. The suite pins it through `getString()` and, for the revoke lines, the colour: a revoke whose ack says `nothing_to_withdraw`, a revoke that withdrew one or whose server sent no `result`, and the hard and soft lines. The dispatch, the authentication guard and the follow-up snapshot pull are not covered.

- **`successComponent_revoke_nothingToWithdraw_saysNoActiveRsvp`**: A revoke with `result` `nothing_to_withdraw` prints the no-RSVP line in gray.
  - The text equals `"You had no active RSVP to withdraw."`.
  - The style colour equals gray.
- **`successComponent_revoke_withdrawn_saysWithdrawn`**: A revoke with `result` `withdrawn` prints the withdrawn line in gray.
  - The text equals `"Your RSVP has been withdrawn."`.
  - The style colour equals gray.
- **`successComponent_revoke_nullResult_saysWithdrawn`**: A revoke whose server sent no `result` gets the withdrawn line.
  - The text equals `"Your RSVP has been withdrawn."`, for a two-argument `Ack(true, null)`.
  - The style colour equals gray.
- **`successComponent_hard_saysHardRsvpd`**: A hard RSVP says it was recorded as hard.
  - The text equals `"You have HARD RSVP'd for the next anni."`, for `result` `recorded`.
- **`successComponent_soft_saysSoftRsvpd`**: A soft RSVP says it was recorded as soft.
  - The text equals `"You have SOFT RSVP'd for the next anni."`, for an ack with no `result`.
- **`successComponent_nothingToWithdrawOnAHardRsvp_isIgnored`**: `nothing_to_withdraw` changes only a revoke's line.
  - The text equals `"You have HARD RSVP'd for the next anni."`, for a `hard` notice with `result` `nothing_to_withdraw`.

## `org.wynnvets.mwe.anni.mode`

### `AnniModeTest`

Test: [`AnniModeTest.java`](../src/test/java/org/wynnvets/mwe/anni/mode/AnniModeTest.java) · Subject: [`AnniMode`](../src/client/java/org/wynnvets/mwe/anni/mode/AnniMode.java)

`AnniMode` is the three-value enum (silent, passive, aggressive) for how much anni functionality a user runs, persisted in config as a lowercase string. The suite covers its two pure string conversions, `toConfigValue` and `fromString`, and pins that both fold case with `Locale.ROOT`, so a Turkish default locale neither writes a dotless "passıve" nor fails to read the modes back. It also pins that unknown or null input reads as `SILENT`. `fromConfig` is not covered because it reaches `VetsConfig`; the locale tests set `Locale.setDefault` and an `@AfterEach` restores it.

- **`toConfigValue_isPlainLowercaseUnderATurkishDefaultLocale`**: With a Turkish default locale, `toConfigValue()` yields "silent", "passive" and "aggressive" for the three modes.
  - with the default locale set to `tr`, `toConfigValue()` equals `"silent"` for `SILENT`, `"passive"` for `PASSIVE`, `"aggressive"` for `AGGRESSIVE`.
- **`fromString_roundTripsEveryModeUnderATurkishDefaultLocale`**: With a Turkish default, every mode is recovered from both its config value and its upper-case enum name.
  - with the default locale set to `tr`, for each `mode` in `AnniMode.values()` (`SILENT`, `PASSIVE`, `AGGRESSIVE`): `fromString(mode.toConfigValue())` is `mode`.
  - with the default locale set to `tr`, for each `mode` in `AnniMode.values()`: `fromString(mode.name())` is `mode` (the upper-case constant name, e.g. `"PASSIVE"`).
- **`fromString_readsTheDotlessSpellingAnOlderBuildWrote`**: The dotless-i spellings an older build wrote ("passıve", "aggressıve", "sılent") read back as `PASSIVE`, `AGGRESSIVE` and `SILENT`.
  - `fromString("pass" + U+0131 + "ve")` is `PASSIVE` (the dotless i, U+0131, is the source's escape for the lower-case i).
  - `fromString("aggress" + U+0131 + "ve")` is `AGGRESSIVE`.
  - `fromString("s" + U+0131 + "lent")` is `SILENT`.
- **`fromString_nullAndUnknownAreSilent`**: `null` and the unknown string "loud" both return `SILENT`.
  - `fromString(null)` is `SILENT`.
  - `fromString("loud")` is `SILENT`.

## `org.wynnvets.mwe.anni.network`

### `AnniRsvpClientTest`

Test: [`AnniRsvpClientTest.java`](../src/test/java/org/wynnvets/mwe/anni/network/AnniRsvpClientTest.java) · Subject: [`AnniRsvpClient`](../src/client/java/org/wynnvets/mwe/anni/network/AnniRsvpClient.java)

`AnniRsvpClient.parseAck` reads an `anni_rsvp_response` frame into an `Ack(ok, detail, result)`. The suite pins the three fields, including that each optional one reads as null when absent, JSON null or not a string. The FIFO queue, the 8 s deadline and the frame send are not covered. Frames are parsed from JSON text.

- **`parseAck_okWithResult`**: An ok frame carrying `result` keeps it.
  - `ack.ok()` is true, for `{"status": "ok", "detail": null, "result": "nothing_to_withdraw"}`.
  - `ack.detail()` is null.
  - `ack.result()` equals `"nothing_to_withdraw"`.
- **`parseAck_okWithoutResult_resultNull`**: An ok frame with no `result` (an older server) has a null one.
  - `ack.ok()` is true, for `{"status": "ok"}`.
  - `ack.result()` is null.
  - `ack` equals `new Ack(true, null)`.
- **`parseAck_errorWithDetail`**: An error frame keeps its detail and has no result.
  - `ack.ok()` is false, for `{"status": "error", "detail": "RSVP is closed (within 90 min)"}`.
  - `ack.detail()` equals `"RSVP is closed (within 90 min)"`.
  - `ack.result()` is null.
- **`parseAck_nullStatus_isError`**: A null or missing status is an error.
  - `ack.ok()` is false, for `{"status": null}`.
  - `ack.ok()` is false, for `{}`.
- **`parseAck_nonStringResult_readsAsNull`**: A `result` that is not a string reads as null.
  - `result()` is null, for `{"status": "ok", "result": 3}`.
  - `result()` is null, for `{"status": "ok", "result": null}`.

## `org.wynnvets.mwe.anni.outline`

### `AnniOutlinePaletteTest`

Test: [`AnniOutlinePaletteTest.java`](../src/test/java/org/wynnvets/mwe/anni/outline/AnniOutlinePaletteTest.java) · Subject: [`AnniOutlinePalette`](../src/client/java/org/wynnvets/mwe/anni/outline/AnniOutlinePalette.java)

`AnniOutlinePalette.chatFormattingForRole` maps an anni role code (fill, tank, heal/healer, tertiary, secondary, primary) to the `ChatFormatting` colour the highlight overlay uses, falling back to gray; the chat surfaces read the same table through `AnniHoverBuilder.roleColor`, which delegates here. The suite pins the seven-arm table, the gray fallback for null, empty, unknown and untrimmed input, case-insensitive matching, and that the fold is independent of the JVM default locale. The palette declares no static state and no Wynntils types, which is what lets it load in a test; the locale test sets `Locale.setDefault` and an `@AfterEach` restores it.

- **`chatFormattingForRole_mapsEveryKnownRole`**: FILL is white, TANK aqua, HEAL and HEALER both green, TERTIARY light purple, SECONDARY yellow and PRIMARY red.
  - `AnniOutlinePalette.chatFormattingForRole(role)` is the same instance as the listed `ChatFormatting` for: `"FILL"` WHITE, `"TANK"` AQUA, `"HEAL"` GREEN, `"HEALER"` GREEN, `"TERTIARY"` LIGHT_PURPLE, `"SECONDARY"` YELLOW, `"PRIMARY"` RED.
- **`chatFormattingForRole_nullAndUnknownFallBackToGray`**: `null`, "", "SUPPORT" and " TANK " (with surrounding spaces, so no trimming) all return gray.
  - `chatFormattingForRole(role)` is the same instance as `ChatFormatting.GRAY` for `role` = `null`, `""`, `"SUPPORT"`, `" TANK "` (the padded string is not trimmed, so it matches no arm).
- **`chatFormattingForRole_foldsCase`**: "tank", "Tank" and "tertiary" resolve to aqua, aqua and light purple.
  - `chatFormattingForRole(role)` is the same instance as the listed `ChatFormatting` for: `"tank"` AQUA, `"Tank"` AQUA, `"tertiary"` LIGHT_PURPLE.
- **`chatFormattingForRole_isUnaffectedByATurkishDefaultLocale`**: Regression guard: under a Turkish default, "fill", "primary" and "tertiary" still return white, red and light purple instead of falling through to gray.
  - with the default locale set to `tr`, `chatFormattingForRole(role)` is the same instance as the listed `ChatFormatting` for: `"fill"` WHITE, `"primary"` RED, `"tertiary"` LIGHT_PURPLE.

## `org.wynnvets.mwe.anni.render`

### `AnniCommandRendererTest`

Test: [`AnniCommandRendererTest.java`](../src/test/java/org/wynnvets/mwe/anni/render/AnniCommandRendererTest.java) · Subject: [`AnniCommandRenderer`](../src/client/java/org/wynnvets/mwe/anni/render/AnniCommandRenderer.java)

`AnniCommandRenderer` builds the chat output of `/wv anni`. The suite pins `render`'s null contract (an external user with an announced anni gets `null` so the caller falls back to the legacy stamp text), plus string-form goldens for the mode-switch block, the prediction line and the countdown, and boundary tables for the two hour formatters. It forces the external branch with `setExternalOverride(TRUE)` (reset to `null` after each test) to avoid reaching `VetsConfig`, and compares `Component.toString()` goldens, which are tied to Minecraft's string form. The prediction tests read the real clock and compute the expected date and time in the JVM's default zone, and skip via `assumeTrue` if the clock moved 30 minutes or more during the call.

- **`render_returnsNullForAnExternalUserWithAnAnniMoreThanTwoHoursOut`**: With the external override on, `render` of an announced anni 8 hours away returns `null`.
  - `AnniCommandRenderer.render(announcedIn(8L * 3600L))` is null, with the external override set to `Boolean.TRUE`; `announcedIn(s)` is a snapshot whose event has `announced` true and `stamp_epoch` = now + `s` seconds, here 28800 s (8 h) out.
- **`render_returnsNullForAnExternalUserWithAnAnniWithinTwoHours`**: With the external override on, `render` of an announced anni 600 seconds away returns `null`.
  - `AnniCommandRenderer.render(announcedIn(600L))` is null, with the external override set to `Boolean.TRUE`; the announced anni is 600 s (10 min) out.
- **`modeSwitchBlock_offersTheThreeModes`**: `renderModeSwitchBlock()` equals a golden with a yellow bold "Change Anni Mode?" header and Silent, Passive and Aggressive buttons, each running `/wv anni <mode>` and carrying a hover description.
  - `AnniCommandRenderer.renderModeSwitchBlock().toString()` equals a golden `Component.toString()`: root text `Change Anni Mode?` (yellow, bold) with siblings in order: ` (Click:)` (gray, not bold); a `\n` literal; one empty component holding three bracketed buttons joined by ` | ` (dark_gray). `[Silent]`: gray not-bold brackets, `Silent` white not-bold, click RunCommand `/wv anni silent`, hover ShowText gray `Anni features off`. `[Passive]`: dark_green not-bold brackets, `Passive` green not-bold, click RunCommand `/wv anni passive`, hover ShowText gray `Anni features recommended for most folks experienced at attending vets-annis`. `[Aggressive]`: dark_red not-bold brackets, `Aggressive` red not-bold, click RunCommand `/wv anni aggressive`, hover ShowText gray `Anni features recommended for folks attending their first vets-anni`.
- **`predictionLine_saysHowFarOffTheMedianIsAndWhen`**: For a median 72 hours out and a 10.6-hour window, the line equals a golden reading "72h from now", the date, "@HH:mm" and "±~3h", with the listed colours and styles.
  - Skips the test unless the clock moved less than 1800 s during the call: `Math.abs(Instant.now().getEpochSecond() - before) < 1800L` is true, where `before` is the epoch second read before building the line.
  - `line` (the `toString()` of `AnniCommandRenderer.predictionLine(prediction(median, 10.6))`, with `median` = `before` + 72 h and window 10.6 h) equals the `PREDICTION_72H` golden with its date and time tokens filled in by `dateOf(median)` (pattern `MMM d`, system default zone) and `timeOf(median)` (pattern `HH:mm`, system default zone). The golden is root `Prediction: ` (gold) with siblings in order: `72h` (yellow); ` from now ` (gold); `|` (white, bold); ` <date> ` (yellow); `@<time>` (gold); `±~3h` (gray, italic).
- **`predictionLine_saysOverdueOnceTheMedianHasPassed`**: For a median 3 hours in the past, the plain text is "Prediction: 3h overdue", then the date and time, then "±~3h".
  - Skips the test unless the clock moved less than 1800 s during the call: `Math.abs(Instant.now().getEpochSecond() - before) < 1800L` is true, where `before` is the epoch second read before building the line.
  - `line` (the plain `getString()` of `AnniCommandRenderer.predictionLine(prediction(median, 10.6))`, with `median` = `before` - 3 h and window 10.6 h) equals `"Prediction: 3h overdue | " + dateOf(median) + " @" + timeOf(median) + "±~3h"`, where `dateOf` uses pattern `MMM d` and `timeOf` uses pattern `HH:mm`, both in the system default zone.
- **`countdown_picksItsResolutionByMagnitude`**: `appendCountdown` gives aqua digits with dark-aqua units: seconds only for 59, "1m 00s" for 60 and "1h 0m" for 3600, as component goldens.
  - `countdown(59L).toString()` equals `empty[siblings=[literal{59}[style={color=aqua}], literal{s}[style={color=dark_aqua}]]]`; `countdown(n)` appends `AnniCommandRenderer.appendCountdown` output for `n` seconds onto an empty root component. So 59 s is a seconds-only form: `59` aqua, `s` dark_aqua.
  - `countdown(60L).toString()` equals `empty[siblings=[literal{1}[style={color=aqua}], literal{m }[style={color=dark_aqua}], literal{00}[style={color=aqua}], literal{s}[style={color=dark_aqua}]]]`. So 60 s is a minutes-and-seconds form: `1` aqua, `m ` dark_aqua, `00` aqua, `s` dark_aqua.
  - `countdown(3600L).toString()` equals `empty[siblings=[literal{1}[style={color=aqua}], literal{h }[style={color=dark_aqua}], literal{0}[style={color=aqua}], literal{m}[style={color=dark_aqua}]]]`. So 3600 s is an hours-and-minutes form: `1` aqua, `h ` dark_aqua, `0` aqua, `m` dark_aqua.
- **`countdown_atEachBoundary`**: The countdown text is "0s" for -5 and 0, "59s", "1m 00s", "1m 01s", "59m 59s", "1h 0m" and "2h 1m" for 7261.
  - Plain text (`getString()`) of `countdown(s)` equals the expected string, for each `s` in seconds: -5 -> `"0s"`; 0 -> `"0s"`; 59 -> `"59s"`; 60 -> `"1m 00s"`; 61 -> `"1m 01s"`; 3599 -> `"59m 59s"`; 3600 -> `"1h 0m"`; 7261 -> `"2h 1m"`.
- **`coarseHours_atEachBoundary`**: `formatCoarseHours` gives "<1m" for 0 or less, "1m" up to 119 seconds, "2m" at 120, "59m" at 3599, "1h" at 3600 and 5399, "2h" at 5400, and "60664h" for 60664 hours.
  - `AnniCommandRenderer.formatCoarseHours(s)` equals the expected string, for each `s` in seconds: -5 -> `"<1m"`; 0 -> `"<1m"`; 1 -> `"1m"`; 119 -> `"1m"`; 120 -> `"2m"`; 3599 -> `"59m"`; 3600 -> `"1h"`; 5399 -> `"1h"`; 5400 -> `"2h"`; 60664 * 3600 -> `"60664h"`.
- **`uncertainty_atEachBoundary`**: `formatUncertainty` gives "0h" for 0 or less, "1min" for 0.001, "29min" for 0.49, "1h" for 0.5 and 1.49, "2h" for 1.5 and "3h" for 3.06.
  - `AnniCommandRenderer.formatUncertainty(h)` equals the expected string, for each `h` in hours (double): -1.0 -> `"0h"`; 0.0 -> `"0h"`; 0.001 -> `"1min"`; 0.49 -> `"29min"`; 0.5 -> `"1h"`; 1.49 -> `"1h"`; 1.5 -> `"2h"`; 3.06 -> `"3h"`.

### `AnniHoverBuilderTest`

Test: [`AnniHoverBuilderTest.java`](../src/test/java/org/wynnvets/mwe/anni/render/AnniHoverBuilderTest.java) · Subject: [`AnniHoverBuilder`](../src/client/java/org/wynnvets/mwe/anni/render/AnniHoverBuilder.java)

A role's link comes with the snapshot, and Minecraft does not check the scheme of a link a mod builds. The suite pins that `safeOpenUrl` makes a click only of web links.

- **`aWebLinkIsKept`**: An `https`, an `http` and an upper-case `HTTPS` address.
  - For each: the click's `uri()` equals `URI.create(url)`.
- **`anythingElseOpensTheDocs`**: A `file`, `steam`, `discord` and `javascript` address, one without a scheme, text that is no address, the empty string and null.
  - For each: the click's `uri()` equals `URI.create(DOCS_ANNI_BASE)`.

### `AnniOnboardingBlocksTest`

Test: [`AnniOnboardingBlocksTest.java`](../src/test/java/org/wynnvets/mwe/anni/render/AnniOnboardingBlocksTest.java) · Subject: [`AnniOnboardingBlocks`](../src/client/java/org/wynnvets/mwe/anni/render/AnniOnboardingBlocks.java)

`AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock` builds the registration block shown by `/wv anni` when no anni is announced. The suite holds `Component.toString()` goldens for the two shapes a test can build: the nudge to choose roles on the anni registration page for a user without a registration or roles, and the fill-only explainer for a registered user with no roles. The goldens include text, colour, flags, click events and links, and are tied to Minecraft's string form. For a player with roles the block is `null` (their roles go beside the dashboard link), and `vetsNotAnnouncedRoles`, that roles line, is `null` for everyone else; both nulls are pinned, as is `showsUnregisteredNudge`, which tells the render to leave out its dashboard link line above the nudge. The roles line itself is not covered because its role chips reach `VetsConfig`. Snapshots are built from JSON strings via `AnniSnapshot.fromJson`.

- **`registrationBlock_withNoRegistration_isTheUnregisteredNudge`**: With an empty snapshot (`{}`), the block equals the golden nudge, with a clickable `anni.wynnvets.org/me` link and an italic dark-red explanation.
  - `AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock(snapshot("{}")).toString()` equals the `UNREGISTERED_NUDGE` golden (snapshot with no registration). The golden is root `You have not yet chosen your roles on ` (red, bold) with siblings in order: `anni.wynnvets.org/me` (yellow, bold, underlined, click OpenUrl `https://anni.wynnvets.org/me`); `!` (red, not bold); a `\n` literal; `Doing so unlocks all sorts of features,` newline `and helps us organise vets guild annis!` (dark_red, not bold, italic; the break keeps "organise" from wrapping onto a line of its own).
- **`registrationBlock_whenNotRegistered_isTheSameNudge`**: A snapshot with `registration.registered` false produces exactly the same nudge golden.
  - `AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock(notRegistered).toString()` equals the same `UNREGISTERED_NUDGE` golden, for `notRegistered` = a snapshot parsed from `{"registration": {"registered": false}}`.
- **`showsUnregisteredNudge_onlyWithoutARegistration`**: The predicate the not-announced render uses to leave out its dashboard link line is true exactly when the block is the nudge.
  - `showsUnregisteredNudge` is true for `{}` and for `registration.registered` false, and false for `registered` true with empty `roles`.
- **`registrationBlock_registeredWithNoRoles_isTheFillOnlyExplainer`**: A snapshot with `registered` true and an empty `roles` array produces the golden fill-only explainer, with the fill-builds docs link and a "here" link to the registration page.
  - `AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock(fillOnly).toString()` equals a golden `Component.toString()`, for `fillOnly` = a snapshot parsed from `{"registration": {"registered": true, "roles": []}}`. Root `You have not yet indicated any role capabilities!` (yellow, bold, italic) with siblings in order: `\n`; `We will try our best to slot you in a ` (gold, not bold, italic); `fill slot` (gold, not bold, italic, underlined, click OpenUrl `https://www.wynnvets.org/docs/guild/anni/#fill-builds`); `, but our capacity to do this is unfortunately limited!` (gold, not bold, italic); `\n`; `In the likely event we are unable to offer enough fill slots, we will prioritise those who have attended the fewest Annis.` (colour `#7E7E7E`, not bold, italic); `\n`; `If you believe you are able to claim a role, please do so ` (white, bold, italic); `here` (aqua, bold, italic, underlined, click OpenUrl `https://anni.wynnvets.org/me`); `!` (white, bold, italic).

- **`registrationBlock_withRoles_isNull`**: A registered player with roles gets no block under the prediction.
  - `AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock(withRoles)` is null, for `withRoles` = a snapshot parsed from `{"registration": {"registered": true, "roles": [{"role": "TANK"}]}}`.
- **`rolesLine_isNullWithoutRoles`**: The roles line beside the link is absent for every player without roles.
  - `AnniOnboardingBlocks.vetsNotAnnouncedRoles` is null for `snapshot("{}")`, for `{"registration": {"registered": false}}` and for `{"registration": {"registered": true, "roles": []}}`.

### `AnniStatusSectionsTest`

Test: [`AnniStatusSectionsTest.java`](../src/test/java/org/wynnvets/mwe/anni/render/AnniStatusSectionsTest.java) · Subject: [`AnniStatusSections`](../src/client/java/org/wynnvets/mwe/anni/render/AnniStatusSections.java)

`AnniStatusSections` builds the individual lines of the `/wv anni` status output: assigned role, attendance chance, party assignment, the RSVP upgrade prompt, and the own-role lookup. The suite holds `Component.toString()` goldens (text, colour, flags, click and hover) for the arms that do not reach `VetsConfig`, and checks `findOwnRole` directly. The goldens are tied to Minecraft's string form, and snapshots are built from JSON strings via `AnniSnapshot.fromJson`. Arms that need `VetsConfig`, such as the registration section, role chips, the RSVP section and party blocks with a party, are not covered.

- **`assignedRole_withNoRoleToShow_isTbd`**: Both an empty snapshot and one whose party does not contain the player's `mc_uuid` render "Assigned Role: TBD" in gray.
  - `AnniStatusSections.assignedRoleSection(snapshot("{}")).toString()` equals `literal{Assigned Role: }[style={color=gray}, siblings=[literal{TBD}[style={color=gray}]]]` (label `Assigned Role: ` gray, then `TBD` gray) for an empty snapshot.
  - `AnniStatusSections.assignedRoleSection(notInTheParty).toString()` equals the same `Assigned Role: ` / `TBD` (both gray) golden, for `notInTheParty` = a snapshot with `mc_uuid` `cccc-3` and a board in state `party` whose only member is uuid `aaaa-1` with role `TANK`.
- **`attendance_inAParty_isAssigned`**: Board state "party" gives "Attendance Chance: ASSIGNED" in bold light purple.
  - `AnniStatusSections.attendanceSection(board("{\"state\": \"party\"}")).toString()` equals `literal{Attendance Chance: }[style={color=gray}, siblings=[literal{ASSIGNED}[style={color=light_purple,bold}]]]`; `board(j)` is a snapshot whose `board` is `j`. Label gray, `ASSIGNED` light_purple bold.
- **`attendance_wontAssign_isCouldNotAssign`**: Board state "wont_assign" gives "COULD NOT ASSIGN" in bold red.
  - `AnniStatusSections.attendanceSection(board("{\"state\": \"wont_assign\"}")).toString()` equals `literal{Attendance Chance: }[style={color=gray}, siblings=[literal{COULD NOT ASSIGN}[style={color=red,bold}]]]`. Label gray, `COULD NOT ASSIGN` red bold.
- **`attendance_unassignedWithNoAttendance_isTheUnknownBar`**: Board state "unassigned" with no attendance data gives the gray "attendance: unknown" text.
  - `AnniStatusSections.attendanceSection(board("{\"state\": \"unassigned\"}")).toString()` equals `literal{Attendance Chance: }[style={color=gray}, siblings=[literal{attendance: unknown}[style={color=gray}]]]`. Label gray, `attendance: unknown` gray (board has no attendance).
- **`attendance_isDroppedForAnyOtherState`**: State "unplaced", a board with no state, and an empty snapshot all return `null`.
  - `AnniStatusSections.attendanceSection(board("{\"state\": \"unplaced\"}"))` is null.
  - `AnniStatusSections.attendanceSection(board("{}"))` is null (board with no state).
  - `AnniStatusSections.attendanceSection(snapshot("{}"))` is null (no board).
- **`board_withNoBoard_isEmpty`**: An empty snapshot and an empty board both render the `empty` component.
  - `boardLine(snapshot("{}"))` equals `"empty"`; `boardLine(s)` is `AnniStatusSections.boardSection(s).toString()`. A snapshot with no board gives an empty component.
  - `boardLine(board("{}"))` equals `"empty"` (a board with no state gives an empty component).
- **`board_unplaced`**: State "unplaced" renders a yellow "unplaced" followed by the gray "register & RSVP to join the placement queue" text.
  - `boardLine(board("{\"state\": \"unplaced\"}"))` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{unplaced}[style={color=yellow}], literal{ - register & RSVP to join the placement queue}[style={color=gray}]]]`. Label gray, `unplaced` yellow, ` - register & RSVP to join the placement queue` gray.
- **`board_unassigned`**: State "unassigned" renders a gold "unassigned", a dark-gray separator and a gray "Awaiting placement".
  - `boardLine(board("{\"state\": \"unassigned\"}"))` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{unassigned}[style={color=gold}], literal{ - }[style={color=dark_gray}], literal{Awaiting placement}[style={color=gray}]]]`. Label gray, `unassigned` gold, ` - ` dark_gray, `Awaiting placement` gray.
- **`board_wontAssign_withAReason`**: State "wont_assign" with `wont_reason` "no healer slots" renders a bold red "won't assign" followed by " - no healer slots".
  - `boardLine(...)` for a board `{"state": "wont_assign", "wont_reason": "no healer slots"}` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{won't assign}[style={color=red,bold}], literal{ - no healer slots}[style={color=gray}]]]`. Label gray, `won't assign` red bold, ` - no healer slots` gray.
- **`board_wontAssign_withNoOrAnEmptyReason`**: State "wont_assign" with a missing or empty `wont_reason` renders only the bold red "won't assign".
  - `boardLine(board("{\"state\": \"wont_assign\"}"))` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{won't assign}[style={color=red,bold}]]]` (no reason segment).
  - `boardLine(board("{\"state\": \"wont_assign\", \"wont_reason\": \"\"}"))` equals the same golden: label gray, `won't assign` red bold, no reason segment for an empty reason.
- **`board_anUnknownState_isPrintedLowerCased`**: An unrecognised state "Mystery" is printed lower-cased as gray "mystery".
  - `boardLine(board("{\"state\": \"Mystery\"}"))` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{mystery}[style={color=gray}]]]`. State `Mystery` is printed lower-cased as `mystery`, gray.
- **`board_inAPartyWithNoPartyYet_isDetailsPending`**: State "party" with no party object renders gray "party (details pending)".
  - `boardLine(board("{\"state\": \"party\"}"))` equals `literal{Party Assignment: }[style={color=gray}, siblings=[literal{party (details pending)}[style={color=gray}]]]`. Label gray, `party (details pending)` gray.
- **`upgradePrompt_offersHardThenSoft`**: `rsvpUpgradePrompt()` equals a golden `(Change? [Hard] [Soft])` with clickable "Hard" and "Soft" buttons that suggest `/wv anni rsvp hard` and `/wv anni rsvp soft`, each with a requirement hover.
  - `AnniStatusSections.rsvpUpgradePrompt().toString()` equals a golden `Component.toString()`: an empty component (style gray) with siblings in order: `(Change? ` (gray); an empty component (click SuggestCommand `/wv anni rsvp hard`, hover ShowText gray `HRSVP - confirms you WILL be there.` newline `Requirement: arrive at least 20 mins before anni starts, or your slot may be reassigned to a walk-in.` newline `Click to suggest /wv anni rsvp hard.`) holding `[` dark_aqua, `Hard` aqua, `]` dark_aqua; ` ` (gray); an empty component (click SuggestCommand `/wv anni rsvp soft`, hover ShowText gray `SRSVP - confirms you'll PROBABLY be there.` newline `Requirement: arrive at least 40 mins before anni starts, or your slot may be reassigned.` newline `Click to suggest /wv anni rsvp soft.`) holding `[` dark_green, `Soft` green, `]` dark_green; `)` (gray).
- **`findOwnRole_matchesTheUuidIgnoringCase`**: Looking up "aaaa-1" and "BBBB-2" in a party holding "AAAA-1" and "bbbb-2" returns "TANK" and "FILL".
  - `AnniStatusSections.findOwnRole(p, "aaaa-1")` equals `"TANK"`, for `p` = a party with members uuid `AAAA-1` role `TANK` and uuid `bbbb-2` role `FILL` (uuid compared ignoring case).
  - `AnniStatusSections.findOwnRole(p, "BBBB-2")` equals `"FILL"` for the same `p`.
- **`findOwnRole_isNullWhenAbsentOrUnknown`**: An absent UUID, a null UUID and a null party all return `null`.
  - `AnniStatusSections.findOwnRole(p, "cccc-3")` is null, for `p` = a party whose only member is uuid `aaaa-1` role `TANK`.
  - `AnniStatusSections.findOwnRole(p, null)` is null for the same `p`.
  - `AnniStatusSections.findOwnRole(party("null"), "aaaa-1")` is null, where the party's `members` JSON is `null`.

## `org.wynnvets.mwe.anni.state`

### `AnniSnapshotsTest`

Test: [`AnniSnapshotsTest.java`](../src/test/java/org/wynnvets/mwe/anni/state/AnniSnapshotsTest.java) · Subject: [`AnniSnapshots`](../src/client/java/org/wynnvets/mwe/anni/state/AnniSnapshots.java)

`AnniSnapshots` holds the four shared accessors for fields the anni diffing code reads from an `AnniSnapshot`: the assigned role, the party ordinal, the party world and the RSVP notice. The suite pins that each returns the field when present and `null` when any nested object is missing or the snapshot itself is `null`, which is a legal cache state. It also pins two arms that look redundant: party ordinal 0 reads as unassigned, and a revoked RSVP reads as absent. Fixtures are built from `JsonObject`s through `AnniSnapshot.fromJson`, with no mocking, and the null cases are one method per accessor so a single deleted guard shows up as a single failure.

- **`allFourReadTheirFieldOffAPopulatedSnapshot`**: A fully populated snapshot gives role "TANK", party ordinal 3, party world "EU5" and RSVP notice "hard".
  - `AnniSnapshots.role(snapshot)` equals `"TANK"`, where `snapshot` has `board.role` = `"TANK"`, `board.party` = {ordinal `3`, world `"EU5"`} and `rsvp` = {notice `"hard"`, revoked `false`}.
  - `AnniSnapshots.partyOrdinal(snapshot)` equals `Integer.valueOf(3)`.
  - `AnniSnapshots.partyWorld(snapshot)` equals `"EU5"`.
  - `AnniSnapshots.rsvpNotice(snapshot)` equals `"hard"`.
- **`allFourReturnNullOnAnEmptySnapshot`**: `fromJson({})` gives `null` from all four accessors.
  - `AnniSnapshots.role(empty)` is null, where `empty` = `AnniSnapshot.fromJson({})` (no `board`, no `rsvp`).
  - `AnniSnapshots.partyOrdinal(empty)` is null.
  - `AnniSnapshots.partyWorld(empty)` is null.
  - `AnniSnapshots.rsvpNotice(empty)` is null.
- **`partyAccessorsReturnNullWhenTheBoardHasNoParty`**: A board with a role but no party gives role "HEALER" while party ordinal and party world are `null`.
  - `AnniSnapshots.role(snapshot)` equals `"HEALER"`, where `snapshot` has a `board` with `role` `"HEALER"` and no `party`.
  - `AnniSnapshots.partyOrdinal(snapshot)` is null.
  - `AnniSnapshots.partyWorld(snapshot)` is null.
- **`roleReturnsNullOnANullSnapshot`**: `role(null)` returns `null`.
  - `AnniSnapshots.role(null)` is null.
- **`partyOrdinalReturnsNullOnANullSnapshot`**: `partyOrdinal(null)` returns `null`.
  - `AnniSnapshots.partyOrdinal(null)` is null.
- **`partyWorldReturnsNullOnANullSnapshot`**: `partyWorld(null)` returns `null`.
  - `AnniSnapshots.partyWorld(null)` is null.
- **`rsvpNoticeReturnsNullOnANullSnapshot`**: `rsvpNotice(null)` returns `null`.
  - `AnniSnapshots.rsvpNotice(null)` is null.
- **`partyOrdinalReturnsNullForOrdinalZeroRatherThanZero`**: A party object with no ordinal (which collapses to 0) yields `null` from `partyOrdinal`, while `partyWorld` still reads "EU5".
  - `AnniSnapshots.partyOrdinal(snapshot)` is null, where `snapshot` has a `board.party` with world `"EU5"` and no `ordinal` key (so the primitive reads as 0 but must not be returned as 0).
  - `AnniSnapshots.partyWorld(snapshot)` equals `"EU5"`.
- **`rsvpNoticeReturnsNullWhenTheRsvpIsRevoked`**: An RSVP with notice "hard" and `revoked` true gives `null`, while the populated fixture (revoked false) gives "hard".
  - `AnniSnapshots.rsvpNotice(revoked)` is null, where `revoked` has `rsvp` = {notice `"hard"`, revoked `true`}.
  - `AnniSnapshots.rsvpNotice(populated())` equals `"hard"` (the same notice with `revoked` `false`).

### `AnniWindowsTest`

Test: [`AnniWindowsTest.java`](../src/test/java/org/wynnvets/mwe/anni/state/AnniWindowsTest.java) · Subject: [`AnniWindows`](../src/client/java/org/wynnvets/mwe/anni/state/AnniWindows.java)

`AnniWindows` holds the shared anni timing constants and two predicates: `inHotWindow(secondsUntil)`, true from two hours before the anni stamp until 30 minutes after it, and `hotWindowClosed(anchorStamp, now)`, the watcher's inverted form of the close edge. The suite pins `BAR_WINDOW_SECONDS`, the one constant with no predicate, and checks both predicates at ten boundary values (-1801, -1800, -1799, 0, 5399, 5400, 5401, 7199, 7200, 7201), with both edges inclusive and the two predicates breaking at the same second. There is no clock: `now` is passed in.

- **`barWindowIsNinetyMinutes`**: `BAR_WINDOW_SECONDS` is 5400. It has no predicate, so its value is all there is to pin; its two comparisons, in `AnniSnapshotPoller` and `VetsBossBarManager`, stay at their call sites with floors of their own.
  - `AnniWindows.BAR_WINDOW_SECONDS` equals `5400L` (90 min: the boss bar and the snapshot poll start then).
- **`inHotWindow_openEdgeIsInclusive`**: `inHotWindow` is true for 7199 and 7200 seconds until the anni and false for 7201.
  - `AnniWindows.inHotWindow(s)` for `s` = `7199L` is true, `7200L` is true, `7201L` is false.
- **`inHotWindow_closeEdgeIsInclusive`**: `inHotWindow` is false for -1801 and true for -1800 and -1799.
  - `AnniWindows.inHotWindow(s)` for `s` = `-1801L` is false, `-1800L` is true, `-1799L` is true.
- **`inHotWindow_acceptsEveryInteriorBoundaryValue`**: `inHotWindow` is true for 0, 5399, 5400 and 5401, so the 90-minute mark is interior to the window.
  - `AnniWindows.inHotWindow(s)` is true for `s` = `0L` (the stamp itself), `5399L`, `5400L`, `5401L`.
- **`hotWindowClosed_agreesWithInHotWindowsCloseEdge`**: `hotWindowClosed` is false when the anchor is 1799 or 1800 seconds before `now` and true at 1801.
  - `AnniWindows.hotWindowClosed(NOW + s, NOW)` for `s` = `-1799L` is false, `-1800L` is false, `-1801L` is true, where `NOW` = `1_700_000_000L`.
- **`hotWindowClosed_isTheComplementOfInHotWindowOnceTheWindowHasOpened`**: Across all ten boundary values, the two arrangements agree: once the window has opened (at most `HOT_WINDOW_BEFORE_SECONDS` until the stamp), `hotWindowClosed` is true exactly when `inHotWindow` is false; before it opens, it is not closed.
  - for each `secondsUntil` in `-1801L, -1800L, -1799L, 0L, 5399L, 5400L, 5401L, 7199L, 7200L, 7201L`: `AnniWindows.hotWindowClosed(NOW + secondsUntil, NOW)` equals `secondsUntil <= AnniWindows.HOT_WINDOW_BEFORE_SECONDS && !AnniWindows.inHotWindow(secondsUntil)`; that is true only for `-1801L` and false for the other nine.
- **`hotWindowClosed_isFalseForAStampStillInTheFuture`**: An anchor 7200 or 7201 seconds ahead of `now` is not closed.
  - `AnniWindows.hotWindowClosed(NOW + 7200L, NOW)` is false.
  - `AnniWindows.hotWindowClosed(NOW + 7201L, NOW)` is false.

## `org.wynnvets.rendering.colors`

### `ColorMathTest`

Test: [`ColorMathTest.java`](../src/test/java/org/wynnvets/rendering/colors/ColorMathTest.java) · Subject: [`ColorMath`](../src/client/java/org/wynnvets/rendering/colors/ColorMath.java)

`ColorMath` is arithmetic on one colour: its channels, luma, strongest channel and the mod's single RGB interpolation. The suite pins the interpolation for `t` in `[0, 1]`, the only range its callers feed (endpoints, midpoint rounding half up, independent channels, alpha discarded), and the `double` overload of `interpolateRgb` to the same literals. What it does outside that range is described in `ColorMath`'s Javadoc and not pinned. The class has no supertypes, no static fields and no Minecraft imports, so the suite loads zero Minecraft.

- **`endpointsReturnTheirInputColour`**: Black to white gives black at `t` 0 and white at `t` 1.
  - `ColorMath.interpolateRgb(BLACK, WHITE, 0f)` equals `0x000000`, where `BLACK` = `0x000000` and `WHITE` = `0xFFFFFF`.
  - `ColorMath.interpolateRgb(BLACK, WHITE, 1f)` equals `0xFFFFFF`.
- **`theMidpointRoundsHalfUp`**: At `t` 0.5, black to white gives 0x808080 and black to red gives 0x800000, since 127.5 rounds to 128.
  - `ColorMath.interpolateRgb(BLACK, WHITE, 0.5f)` equals `0x808080`.
  - `ColorMath.interpolateRgb(BLACK, 0xFF0000, 0.5f)` equals `0x800000`.
- **`channelsAreInterpolatedIndependently`**: Interpolating 0x102030 to 0x405060 at 0.5 gives 0x283848.
  - `ColorMath.interpolateRgb(0x102030, 0x405060, 0.5f)` equals `0x283848`.
- **`anAlphaByteOnTheInputIsDiscarded`**: ARGB inputs 0xFF123456 at `t` 0 give 0x123456, and 0xFF000000 at `t` 1 gives 0x000000, so no alpha bits reach the result.
  - `ColorMath.interpolateRgb(0xFF123456, 0xFF123456, 0f)` equals `0x123456`.
  - `ColorMath.interpolateRgb(0xFF000000, 0xFF000000, 1f)` equals `0x000000`.
- **`theDoubleOverloadRoundsLikeTheFloatOneInRange`**: The `double` overload gives the float one's answers at `t` 0.5 and 1.
  - `interpolateRgb(BLACK, WHITE, 0.5)` equals `0x808080`.
  - `interpolateRgb(0x102030, 0x405060, 0.5)` equals `0x283848`.
  - `interpolateRgb(BLACK, WHITE, 1.0)` equals `WHITE`.
- **`theDoubleOverloadDropsAnAlphaByte`**: An alpha byte on either input does not reach the result.
  - `interpolateRgb(0xFF123456, 0xFF123456, 0.25)` equals `0x123456`.
- **`channelsReadTheirOwnEightBits`**: The channel readers return the byte at their shift.
  - `alpha(0x80123456)` equals `0x80`, and `alpha(0xFF123456)` equals `0xFF` (the sign bit does not spread).
  - `red`, `green` and `blue` of `0xFF123456` equal `0x12`, `0x34` and `0x56`.
  - `channel(0xFF123456, 8)` equals `0x34`.
- **`rgbPacksTheChannels`**: Three channels pack into `0xRRGGBB`.
  - `rgb(0x12, 0x34, 0x56)` equals `0x123456`.
- **`lumaWeighsTheChannelsAndIgnoresAlpha`**: Luma is `0.299` red, `0.587` green and `0.114` blue.
  - `luma(0xFFFFFF)` equals 255, and the pure red, green and blue give `0.299 * 255`, `0.587 * 255` and `0.114 * 255`, each within `1e-9`.
  - `luma(0x80123456)` equals `luma(0x123456)`.
- **`theStrongestChannelIsItsShiftOrMinusOneOnATie`**: `strongestChannel` gives the shift of the one channel above the others, and -1 when two or more tie.
  - `0x804020` gives 16, `0x408020` gives 8 and `0x204080` gives 0.
  - A grey (`0x808080`) and each pair tied for the top (`0x808000`, `0x800080`, `0x008080`) give -1.
  - `0xFF800000` gives 16: alpha is ignored.

### `RecoloursTest`

Test: [`RecoloursTest.java`](../src/test/java/org/wynnvets/rendering/colors/RecoloursTest.java) · Subject: [`Recolours`](../src/client/java/org/wynnvets/rendering/colors/Recolours.java)

`Recolours` is the mod's whole-image recolouring: factories returning an `IntUnaryOperator` on one `0xAARRGGBB` pixel, each keeping alpha and clamping. The suite runs each factory pixel by pixel on literal colours through the helper `applied(recolour, pixels...)`: `scale`, `hueOnly`, `ramp`, the outline rules (`Outline.greyBelow`, `Outline.keepNeutralBelow`) and `outlineCutoff`. The multiply, tint and contrast factories are pinned through `TintFactorsTest`.

- **`aTintMultipliesEachChannelRoundedAndKeepsAlpha`**: `tint` by `0xA06540` of `0xFF808080`, `0x80FFFFFF` and `0x00000000`.
  - `argb()` equals `[0xFF503320, 0x80A06540, 0x00000000]`: 128 * 160 / 255 = 80.3, 128 * 101 / 255 = 50.7 and 128 * 64 / 255 = 32.1, rounded.
- **`aWhiteTintChangesNothing`**: `tint` by `0xFFFFFF` of `numbered(3, 2)`.
  - `argb()` equals its copy from before.
- **`multiplyClampsEachChannelAt255`**: `multiply(image, 3.0, 0.5, 1.0)` of `0xFF808080` and `0x40102030`.
  - `argb()` equals `[0xFFFF4080, 0x40301030]`.
- **`scaleTurnsOneColourIntoAnotherAndClampsTheBrighter`**: `scale(from, to)` scales each channel so `from` becomes `to`, and a brighter pixel stops at 255.
  - `scale(0x804020, 0xC0C0C0)` over `0xFF804020`, `0x80804020` and `0xFFFF8040` gives `0xFFC0C0C0`, `0x80C0C0C0` (alpha kept) and `0xFFFFFFFF`.
- **`scaleLeavesAChannelThatIsZeroInTheFromColour`**: A channel that is 0 in `from` cannot be scaled and is left as it is.
  - `scale(0x000000, 0x808080)` over `0xFF105020` gives `0xFF105020`.
- **`hueOnlyTurnsOnlyTheFromColoursHueAndKeepsItsShade`**: `hueOnly(from, to)` recolours only the pixels whose strongest channel is `from`'s, each at its own brightness.
  - `hueOnly(0x204080, 0xC06000)` over `0xFF204080`, `0x80102040`, `0xFF808080` and `0xFF804020` gives `0xFFC06000`, `0x80603000`, and the grey and the brown unchanged.
- **`hueOnlyReachesAColourWithAZeroChannelAndClamps`**: A `from` with a zero channel still reaches the `to` colour, clamped.
  - `hueOnly(0x00F080, 0x6E3CA8)` over `0xFF00FF80` gives `0xFF7540B3`.
- **`hueOnlyRefusesAFromWithoutOneStrongestChannel`**: A `from` that is grey, black or has a tie for its strongest channel is refused.
  - `hueOnly` throws `IllegalArgumentException` for `0x808080`, `0x000000`, `0x808000`, `0x008080` and `0x800080`.
- **`rampPlacesEachPixelAlongTheRampByItsLumaAndKeepsAlpha`**: `ramp(colours)` runs the colours evenly from black to white by a pixel's luma.
  - Over the ramp `0x100000, 0x00FF00, 0x0000F0`, `0xFF000000`, `0x80808080`, `0xFFFFFFFF` and `0x00000000` give `0xFF100000`, `0x8000FE01`, `0xFF0000F0` and `0x00100000`: the ends, nearly the middle at 128 of 255, and alpha as it was.
- **`rampRefusesFewerThanTwoColours`**: One colour is not a ramp.
  - `ramp(List.of(0x808080))` throws `IllegalArgumentException`.
- **`withOutlineTurnsAPixelDarkerThanTheCutoffGrey`**: With `Outline.greyBelow(32)` a pixel darker than the cutoff becomes the grey of its luma, and a brighter one still follows the ramp.
  - Over the ramp, `0xFF191919`, `0xFF201000` and `0xFF808080` give `0xFF191919`, `0xFF131313` and `0xFF00FE01`.
- **`withOutlineKeepsAnOutlinePixelsAlpha`**: The grey an outline pixel turns keeps its alpha.
  - `0x40191919` through `withOutline(ramp, greyBelow(32))` stays `0x40191919`.
- **`withOutlineAtZeroIsTheInnerRecolourAlone`**: A cutoff of 0 makes no pixel outline.
  - Over `0xFF000000`, `0x80808080`, `0xFFFFFFFF` and `0x00000000`, `withOutline(ramp, greyBelow(0))` gives what the ramp alone gives.
- **`keepingANeutralOutlineLeavesItsDarkGreysAndDyesAColouredDark`**: `Outline.keepNeutralBelow(outlineCutoff(main))` leaves near-grey darks undyed and dyes a dark that is not near grey.
  - With `main` `0xD8D8D8` scaled to `0x6CB0F0`: `0xFF353535`, `0x40000000` and `0xFF3A3530` stay as they are, whatever their alpha.
  - `0xFF3A2020` (too far from grey) and `0xFF808080` (above the cutoff) get what the plain scale gives them.
  - `0xFFD8D8D8` becomes `0xFF6CB0F0`.
- **`theBodyOfDarkArtIsNotItsOutline`**: The cutoff is relative to the art's main colour, so dark art's body is dyed.
  - With `main` `0x3B393B` scaled to `0xC96DC6`: `0xFF3B393B` becomes `0xFFC96DC6`; `0xFF242424` gets the plain scale's answer; `0xFF111111` stays.
- **`anOutlinesCutoffIsHalfTheMainColourUpTo64`**: `outlineCutoff(main)` is half the main colour's luma, rounded, and never above 64.
  - `outlineCutoff` of `0xFFFFFF` and `0x808080` equals 64, of `0x424242` equals 33, of `0x000000` equals 0.
- **`greyBelowCountsAPixelWhateverItsSpread`**: `greyBelow` turns any dark pixel grey, where `keepNeutralBelow` keeps only the near-grey ones.
  - `0xFF201000` through `withOutline(ramp, greyBelow(32))` equals `0xFF131313`.
  - The same pixel through `keepNeutralBelow(32)` equals the ramp's own answer for it.
- **`contrastAroundAPivotMovesEachVisibleChannelTowardItAndKeepsAlpha`**: `0xFF000000`, `0x80C8643C` and `0x00FFFFFF`, whose own means are (100, 50, 30), around the pivot (50, 100, 0).
  - After `contrast(image, 0.5, [50, 100, 0])`, `argb()` equals `[0xFF193200, 0x807D641E, 0x00FFFFFF]`: 25, 50, 0 and 125, 100, 30, each channel halfway to the pivot's, alpha kept and the transparent pixel left as it is.
  - `contrast` of one `0xFF64C832` pixel at 3 around (0, 255, 100) gives `[0xFFFF5A00]`: 300 stops at 255, 255 + 3 * (200 - 255) = 90, and -50 stops at 0.
  - `contrast(numbered(3, 2), 0.45)` gives the same `argb()` as `contrast(copy, 0.45, mean(numbered(3, 2)))`: the plain contrast pivots on the image's mean.

### `VanillaGuiColorsTest`

Test: [`VanillaGuiColorsTest.java`](../src/test/java/org/wynnvets/rendering/colors/VanillaGuiColorsTest.java) · Subject: [`VanillaGuiColors`](../src/client/java/org/wynnvets/rendering/colors/VanillaGuiColors.java)

`VanillaGuiColors` holds the vanilla container colours the mod draws in, as ARGB for `GuiGraphicsExtractor`. The suite pins that every one is opaque, since `text` skips a colour whose alpha is 0 and `fill` blends one in at alpha 0, so an RGB value draws nothing. It finds the constants by reflection, so a colour added later is checked without touching the test. The class holds constants only, so the suite loads no Minecraft.

- **`everyColourIsOpaque`**: Every `public static final int` field of `VanillaGuiColors` has alpha `0xFF`.
  - For each such field: `field.getInt(null) >>> 24` equals `0xFF` (message: the field's name).
  - The list of fields found is not empty: a reflection walk that found nothing would check nothing.

## `org.wynnvets.rendering.image`

### `PixelDrawingTest`

Test: [`PixelDrawingTest.java`](../src/test/java/org/wynnvets/rendering/image/PixelDrawingTest.java) · Subject: [`PixelDrawing`](../src/client/java/org/wynnvets/rendering/image/PixelDrawing.java)

`PixelDrawing` holds the guarded fill, edge, outline, nine-slice and stack on `Pixels`. The suite pins each on small hand-built images.

- **`aFillPaintsARectangleThatHoldsOnlyPaletteColours`**: A 4x4 `SLOT` image with one `LIGHT` pixel at (2, 2).
  - `fill(image, Rect(1, 1, 2, 2), PANEL, SLOT_PALETTE)` is true.
  - For each pixel: it equals `PANEL` inside the rectangle and `SLOT` outside.
- **`aFillLeavesARectangleWithAColourOutsideThePaletteAlone`**: One pixel of the rectangle is `0xFF123456`, so the layout has changed.
  - The fill returns false.
  - `argb()` equals its copy from before.
- **`aFillLeavesATranslucentPixelAlone`**: One pixel is `0x808B8B8B`, a palette RGB at half alpha.
  - The fill returns false.
  - `argb()` equals its copy from before.
- **`aFillLeavesARectangleThatLeavesTheImageAlone`**: `Rect(3, 3, 2, 2)` on a 4x4 image.
  - The fill returns false.
  - `argb()` equals its copy from before.
- **`edgeKeepsOnlyThePixelsBesideTransparencyInOneColour`**: `edge` of a 3x3 opaque square in a 5x5 image is its ring in the colour, with nothing in the middle.
- **`edgeCountsTheImagesBorderAsTransparent`**: `edge` of a single opaque pixel is that pixel in the colour.
- **`edgeAlsoDrawsTheInnerPixelsDarkerThanTheBrightnessGiven`**: With a brightness of 30, a pale 3x3 square with a dark middle is drawn whole in the colour; with one that is not above the middle's own, it is the plain ring.
- **`outlinedGrowsTheCanvasAndRingsTheArtInACircle`**: `outlined` of one opaque pixel, thickness 1, is a 3x3 image of the pixel, the outline on its four sides, and nothing in the corners.
- **`outlinedIgnoresAPixelOfLessThanHalfOpacity`**: `outlined` of a faint and an opaque pixel rings only the opaque one, and drops the faint one.
- **`nineSliceCopiesTheCornersAndTilesTheEdgesAndMiddle`**: `nineSlice(numbered(5, 5), Rect(0, 0, 5, 5), 1, 7, 4)`: a one-pixel border and a 3x3 middle.
  - For each output pixel: it equals the source pixel at column `[0, 1, 2, 3, 1, 2, 4][x]` and row `[0, 1, 2, 4][y]`.
- **`nineSliceReadsOnlyItsRegion`**: `nineSlice(numbered(6, 6), Rect(2, 1, 3, 3), 1, 3, 3)`.
  - For each output pixel: it equals the source pixel at (2 + x, 1 + y).
- **`nineSliceShrinksABorderWiderThanHalfTheOutput`**: As Minecraft does, a 2x2 output of `numbered(6, 6)` with a 2-pixel border shows the four corner pixels.
  - `argb()` equals the source pixels at (0, 0), (5, 0), (0, 5) and (5, 5).
- **`nineSliceRefusesARegionItCannotTile`**:
  - `Rect(1, 1, 5, 5)` of a 5x5 source throws `IllegalArgumentException`: the region leaves the image.
  - `Rect(0, 0, 4, 4)` with border 2 throws `IllegalArgumentException`: the borders leave no middle.
- **`stackPutsTheFramesTopToBottom`**: A 2x1 `SLOT` frame over a 2x2 `PANEL` one.
  - `width()` equals 2.
  - `height()` equals 3.
  - `argb()` equals `[SLOT, SLOT, PANEL, PANEL, PANEL, PANEL]`.
- **`stackRefusesNoFramesOrFramesOfDifferentWidths`**:
  - `stack(List.of())` throws `IllegalArgumentException`.
  - `stack([blank(2, 1), blank(3, 1)])` throws `IllegalArgumentException`.

### `PixelsTest`

Test: [`PixelsTest.java`](../src/test/java/org/wynnvets/rendering/image/PixelsTest.java) · Subject: [`Pixels`](../src/client/java/org/wynnvets/rendering/image/Pixels.java)

`Pixels` is a plain ARGB image. The suite pins its size guard, rectangles, per-pixel apply, copies and mean on small hand-built images.

- **`aBlankImageIsFullyTransparent`**: `blank(3, 2)`.
  - `width()` equals 3.
  - `height()` equals 2.
  - `argb()` equals six zeros.
- **`anImageMustHoldExactlyItsPixels`**:
  - `new Pixels(2, 2, new int[3])` throws `IllegalArgumentException`.
  - `new Pixels(0, 2, new int[0])` throws `IllegalArgumentException`.
- **`containsTakesOnlyRectanglesWhollyInside`**: A 4x3 image.
  - `contains(Rect(0, 0, 4, 3))` is true.
  - `contains(Rect(3, 2, 1, 1))` is true.
  - `contains(Rect(3, 2, 2, 1))` is false: it leaves on the right.
  - `contains(Rect(-1, 0, 1, 1))` is false: it starts outside.
  - `contains(Rect(0, 0, 0, 1))` is false: it is empty.
- **`theMeanCountsEachVisiblePixelOnce`**: `0xFF000000`, `0x80FF0000` and `0x00FFFFFF`.
  - `mean(image)` equals `[127.5, 0, 0]`: the half-alpha red counts as much as the black, the invisible white not at all.
  - `mean(blank(2, 2))` is null: nothing visible.
- **`applyReplacesEveryPixelInPlace`**: `apply` runs an operator over every pixel and stores the result.
  - A 2x1 image `{1, 2}` after `apply(pixel -> pixel + 10)` has `argb()` equal to `{11, 12}`.
- **`aCopySharesNothingWithItsOriginal`**: A copy has the size and pixels of the original, and writing to it leaves the original alone.
  - `copy.width()` equals 2 and `copy.height()` equals 1.
  - After `copy.set(0, 0, 9)`, `copy.argb()` equals `{9, 2}`: the original's pixels, then the write.
  - The original's `get(0, 0)` still equals 1.
- **`aRectWritesItselfAsAYamlFlowList`**: A `Rect` writes itself the way the rule file do.
  - `new Rect(97, 17, 74, 36).toYaml()` equals `[97, 17, 74, 36]`.

### `PngCodecTest`

Test: [`PngCodecTest.java`](../src/test/java/org/wynnvets/rendering/image/PngCodecTest.java) · Subject: [`PngCodec`](../src/client/java/org/wynnvets/rendering/image/PngCodec.java)

`PngCodec` writes PNGs in plain Java and decodes through Minecraft's `NativeImage`. Loom puts the natives on the test classpath, so the decoder works under JUnit; the suite reads the writer's output back with `ImageIO`.

- **`theWrittenPngReadsBackPixelForPixel`**: A 3x2 image with opaque, half, quarter and zero alpha, written by `png` and read with `ImageIO`.
  - The read image is not null.
  - Its width equals 3.
  - Its height equals 2.
  - For each pixel: `getRGB(x, y)` equals the written ARGB.
- **`pngSizeReadsTheHeaderAlone`**:
  - `pngSize(png(blank(5, 7)))` equals `[5, 7]`.
  - `pngSize(new byte[30])` throws `IOException`: no PNG signature.
  - `pngSize` of two bytes throws `IOException`.

## `org.wynnvets.rendering.panorama`

### `HostedCubeMapTextureTest`

Test: [`HostedCubeMapTextureTest.java`](../src/test/java/org/wynnvets/rendering/panorama/HostedCubeMapTextureTest.java) · Subject: [`HostedCubeMapTexture`](../src/client/java/org/wynnvets/rendering/panorama/HostedCubeMapTexture.java)

`HostedCubeMapTexture` is Vetlas's cube map texture (a `CubemapTextureProvider`), built from six PNGs held in memory instead of files of the resource packs, so a resource reload never reads the disk. The suite pins the one part that needs no running client: which face each layer takes. Building the texture needs a client and is not tested.

- **`eachLayerTakesTheFaceVanillasSuffixesGiveIt`**: `LAYERS` is the order in which vanilla's `CubemapTextureProvider` reads its faces.
  - `HostedCubeMapTexture.LAYERS` equals the face numbers in vanilla's private `SUFFIXES` (read by reflection, the digit after the underscore of `_1.png`, `_3.png`, and so on), layer by layer.

### `HostedPanoramaTest`

Test: [`HostedPanoramaTest.java`](../src/test/java/org/wynnvets/rendering/panorama/HostedPanoramaTest.java) · Subject: [`HostedPanorama`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java)

`HostedPanorama` pins the two panoramas vetsmod hosts on i.wynnvets.org, Old Detlas and Vetlas: each face's address, size and SHA-256, the path it is kept at, and the folder's name. The suite pins the pins' shape and that every pin feeds the folder's name, since a wrong one only shows as a failed download in game. Whether the hosted files match the pins is not tested here (it needs the network); the download checks it at run time.

- **`everyFaceIsPinnedAtTheTopLevelOfIWynnvetsOrg`**: For each of the two sets, six faces, each at `https://i.wynnvets.org/<name>.png`, with a real hash and size.
  - `faces().size()` is 6.
  - Each face's `uri` matches `https://i\.wynnvets\.org/[A-Za-z0-9]+\.png`: nginx sends only `/<name>.<ext>` to the bucket, so a face in a folder would 404.
  - Each `sha256` is 64 lower-case hex digits, and each `size` is above 0.
  - No two faces, across both sets, share an address or a SHA-256.
- **`eachSetsFolderIsNamedByItsPins`**: `hash()` is 16 lower-case hex digits for each set, and for each face of each set, `hash(faces, path)` with that face's SHA-256 replaced by 64 zeros differs from `hash()`: every pin feeds the folder's name, so a new pin makes a new folder. `OLD_DETLAS` and `VETLAS` differ in `hash()` and in `folderName()`.

### `PanoramaDownloadsTest`

Test: [`PanoramaDownloadsTest.java`](../src/test/java/org/wynnvets/rendering/panorama/PanoramaDownloadsTest.java) · Subject: [`PanoramaDownloads`](../src/client/java/org/wynnvets/rendering/panorama/PanoramaDownloads.java)

`PanoramaDownloads` downloads a hosted panorama when something first wants it, and keeps it whole or not at all. The suite pins its checks over six faces made here (`"face 0"` and so on), each pinned to its own bytes, so no test reaches i.wynnvets.org: a download keeps a face only when it is the pinned file, and reading a kept set checks every face again, deleting a set that changed or lacks a face and latching one that cannot be read. `get` is tested against a `LocalHttpServer` (an HTTP server on this machine). `writeVetlasFolder(root)` writes a folder at `VETLAS`'s place for its current pins holding the test's six faces, which are not `VETLAS`'s pinned files. Each test ends with `clearForTesting()`, which forgets the session's running and failed sets. The threads need a running client and are not tested.

- **`aDownloadKeepsEachFaceAtItsPath`**: `fetch(FACES, PATH, serve)`, with a fetcher that serves each face's bytes, gives a map of `faces/0.png` to `faces/5.png` in order, each holding its face's bytes.
- **`aFaceThatIsNotThePinnedFileFailsTheWholeDownload`**: `fetch` throws `PanoramaDownloads.NotPinnedException`, which is what `read` deletes a set on and not what it marks failed, for a fetcher that returns an empty array (the wrong size) and for one that flips a bit of the right size (the wrong hash), and throws `IOException` for one that throws `IOException("offline")`.
- **`aKeptSetIsReadBackOnlyWhileEveryFaceIsStillThePinnedOne`**: A set installed with `AtomicFolders.install` reads back through `readFolder` as the six faces' bytes. After face 3's file is overwritten with `changed`, `readFolder` throws `NotPinnedException`; after it is deleted, `readFolder` throws `NoSuchFileException`.
- **`aSetThatIsMissingOrChangedReadsAsNothingAndAChangedOneIsDeleted`**: Over a temporary root, `read(root, VETLAS)` is `null` and `state(root, VETLAS)` is `MISSING` while nothing is there. After a folder at `VETLAS`'s name is made holding the test's six faces (not the pinned files), `state` is `HERE`, `read` is `null`, the folder no longer exists, and `state` is `MISSING` again, not `FAILED`: a changed folder is deleted, so the next request downloads it again at once.
- **`aSetThatLacksAFaceIsDeletedSoItIsDownloadedAgain`**: With the folder written and face 0's file deleted (face 0 is read first, so its absence is what the read meets), `read(root, VETLAS)` is `null`, the folder no longer exists, and `state` is `MISSING`, not `FAILED`: an incomplete set is deleted, so the next request downloads it again at once.
- **`aSetThatCannotBeReadIsKeptAndCountsAsFailedSoNothingReadsItAgainAndAgain`**: The same folder, with face 0's file replaced by a folder of that name, which cannot be read but is no sign of a bad download: `read` is `null`, the folder is kept, and `state` is `FAILED` until the next start-up. After face 0's folder is replaced by a file holding face 0's bytes, which can be read again, `read` is still `null` and the folder is still a directory: a failed set is not read again, so it is not found changed and deleted.
- **`aFaceIsReadOnlyFromAnOkThatDeclaresItsPinnedLength`**: Against a `LocalHttpServer` (a `com.sun.net.httpserver.HttpServer` on `127.0.0.1`), `get` of a face pinned to 6 bytes gives the 6 bytes a `200` declaring 6 sends, and throws `IOException` for a `200` declaring 13 (a longer body), a chunked `200` (no length declared), a `404` and a `302` to the good file (redirects are not followed).

## `org.wynnvets.rendering.territory`

### `TerritoryLineManagerTest`

Test: [`TerritoryLineManagerTest.java`](../src/test/java/org/wynnvets/rendering/territory/TerritoryLineManagerTest.java) · Subject: [`TerritoryLineManager`](../src/client/java/org/wynnvets/rendering/territory/TerritoryLineManager.java)

`TerritoryLineManager.boundsIn` reads the bounds `/wv line` draws out of the territory API's answer, once, when it arrives. The suite pins the order of the corners and that an answer of another shape costs only the territory it is wrong about.

- **`theCornersComeLowestFirstWhicheverWayTheAnswerHasThem`**: An aliased territory whose corners are swapped in one direction, and one without an alias.
  - The map's only key is `hegea`.
  - Its bounds are `{-5, -20, 10, 40}`.
- **`aTerritoryDescribedAnyOtherWayIsLeftOutAndTheOthersAreNot`**: A number for a territory, a null location, a corner with one coordinate, a coordinate that is no number, and one territory as expected.
  - The map's only key is `hegea`.
  - For `{}`, the map is empty.
- **`thereAreNoBoundsBeforeAFetch`**: Nothing has been fetched in the test.
  - `getBounds("hegea")` is null.

## `org.wynnvets.retro`

### `LivePackTest`

Test: [`LivePackTest.java`](../src/test/java/org/wynnvets/retro/LivePackTest.java) · Subject: [`LivePack`](../src/client/java/org/wynnvets/retro/LivePack.java)

`LivePack` answers what the retro pack drawn right now holds: the pack's copy of Wynncraft's unique tooltip border, its other copies of Wynncraft's textures, the vanilla item definitions it copied, the items it generated, the `image_edits` it painted and the Avomod item models it left as Avomod's. Every answer is true or present only while the pack is drawn and only if its generation wrote it. The suite drives `RetroModeManager` with reports built in the test; `reset` clears its state after each test.

- **`theLegacyStyleIsDrawnOnlyWhileTheLivePackHasBothItsSprites`**: A report with both sprites, then the pack going live, then a report with the frame alone, then a new reload.
  - After `generated(generatedWith(LEGACY_TOOLTIP_SPRITES))`: `LivePack.isLegacyTooltipStyle()` is false, as the pack is not live yet.
  - After `packWentLive(reloadStarted())`: it is true.
  - After `generated(generatedWith({vetsmod:gui/sprites/tooltip/legacy_frame}))`: it is false; a frame without its background would draw half a border.
  - After a report with both sprites and another `reloadStarted()`: it is false; a reload clears it.
- **`anImageEditCountsOnlyWhileTheLivePackPaintedIt`**: A report that painted `[97, 17, 74, 36]` on `minecraft:gui/container/inventory`, then the pack going live, then a report that painted nothing, then a new reload.
  - After `generated(...)`: `LivePack.imageEdits(inventory)` equals `List.of()`, as the pack is not live yet.
  - After `packWentLive(reloadStarted())`: it equals `[Rect(97, 17, 74, 36)]`.
  - `LivePack.imageEdits("minecraft:gui/container/generic_54")` equals `List.of()`: nothing was painted there.
  - After `generated(generatedWith(Set.of()))`: `LivePack.imageEdits(inventory)` equals `List.of()`; a generation whose guard refused every fill painted nothing.
  - After a report with the rectangle and another `reloadStarted()`: it equals `List.of()`; a reload clears it.
- **`aWynncraftTexturesCopyCountsOnlyWhileTheLivePackWroteIt`**: The real rule file copies `minecraft:gui/container/generic_54` (`chest`) to `vetsmod:gui/container/wynncraft/generic_54` (`copy`); a report that wrote that copy, then the pack going live, then a new reload.
  - After `generated(generatedWith({copy}))`: `LivePack.wynncraftCopy(chest)` equals `Optional.empty()`, as the pack is not live yet.
  - After `packWentLive(reloadStarted())`: it equals `Optional.of(copy)`.
  - `LivePack.wynncraftCopy("minecraft:gui/container/hopper")` equals `Optional.empty()`: its copy was not written.
  - `LivePack.wynncraftCopy(copy)` equals `Optional.empty()`: a copy is found by the texture it copies.
  - After another `reloadStarted()`: `LivePack.wynncraftCopy(chest)` equals `Optional.empty()`.
- **`anItemDefinitionsCopyCountsOnlyWhileTheLivePackWroteIt`**: A report that copied the item definition of `minecraft:bow`, then the pack going live, then a new reload.
  - After `generated(generatedWith({}, {minecraft:bow}, {}))`: `LivePack.itemDefinition("minecraft:bow")` equals `Optional.empty()`, as the pack is not live yet.
  - After `packWentLive(reloadStarted())`: it equals `Optional.of("vetsmod:retro/minecraft/bow")`.
  - `LivePack.itemDefinition("minecraft:stick")` equals `Optional.empty()`: its definition was not copied.
  - After another `reloadStarted()`: `LivePack.itemDefinition("minecraft:bow")` equals `Optional.empty()`.
- **`aGeneratedItemCountsOnlyWhileTheLivePackWroteIt`**: `LivePack.isGeneratedItem` is true for an item the live generation wrote for `accessory_tiers` or `outlined_icons`, and for nothing else.
  - After a generation that wrote `vetsmod:retro/accessory/ring_gold`, `isGeneratedItem` of it is false while the pack is not live.
  - Once the pack is live it is true, and false for `vetsmod:retro/accessory/ring_iron`.
  - After a new reload starts it is false again.
- **`anAvomodModelIsLeftAsAvomodsOnlyWhileThePackWhoseGenerationLeftItIsDrawn`**: A report whose generation left `avomod2:item/scroll_sd` (`scroll`) as Avomod's (`unstubbedWith({scroll})`), then the pack going live, then a new reload.
  - After `generated(unstubbedWith({scroll}))`: `LivePack.isUnstubbedAvomodModel(scroll)` is false, as the pack is not live yet.
  - After `packWentLive(reloadStarted())`: it is true.
  - `isUnstubbedAvomodModel("avomod2:item/potion_sp_strength")` is false: one the generation stubbed, or whose part it had off.
  - After another `reloadStarted()`: `isUnstubbedAvomodModel(scroll)` is false.
- **`aCopiedItemAndAGeneratedItemAreDifferentQuestions`**: The report keeps the copied vanilla item definitions and the generated items apart.
  - With `minecraft:bow` copied and `vetsmod:retro/accessory/ring_gold` generated, and the pack live: `isGeneratedItem("minecraft:bow")` is false.
  - `itemDefinition("vetsmod:retro/accessory/ring_gold")` is empty.

### `RetroCommandsTest`

Test: [`RetroCommandsTest.java`](../src/test/java/org/wynnvets/retro/RetroCommandsTest.java) · Subject: [`RetroCommands`](../src/client/java/org/wynnvets/retro/RetroCommands.java)

`RetroCommands` builds the Brigadier `/wv retro` tree. The suite builds it and checks the shape its Javadoc documents, and pins what the parts commands work out. No command is run: an answer goes through Wynntils' chat and a stored setting through `VetsConfig`. `names(node)` lists a node's children's names in order.

- **`treeBuildsWithItsDocumentedShape`**: `buildCommandTree().build()` yields `retro`.
  - `retro.getName()` equals `"retro"`.
  - `retro.getCommand()` is not null: a bare `retro` says its state.
  - Its children are `on`, `off`, `parts` and `only`.
  - For each of `on` and `off`: it has a command and no children.
- **`turningRetroOnEndsWithItsCreditsOnHoverAndAClickToTheReadme`**: `toggleLine(true, RELOADING)` reads `Retro textures on. Reloading resources… (Hover for credits)`; its last sibling's hover names `wynntils.net`, `wynncraft.com`, `mojang.com`, `vanillatweaks.net` and the README's `Credits section`, and its click opens that section on GitHub.
- **`aFirstOnSaysTheOldTexturesDownloadAndThenHowItWent`**: The fetch of the old clients' textures takes a few seconds before the reload, which would otherwise look stuck.
  - `toggleLine(true, FETCHING)` reads `Retro textures on. Downloading the old textures from Mojang first (this happens once); they should show up in a few seconds… (Hover for credits)`.
  - `fetchedLine(wrote, complete, reloading)`: `fetchedLine(true, true, true)` reads `Retro: the old textures are downloaded. Reloading resources…`; `fetchedLine(false, false, true)` says they could not be downloaded, that today's stand in until the next start-up tries again, and that resources reload.
  - `fetchedLine(true, false, false)` reads `Retro: some of the old textures could not be downloaded; today's stand in for them until the next start-up tries again.`: one client failed and another wrote, and no reload follows.
  - `fetchedLine(true, true, false)` reads `Retro: the old textures are downloaded.`: no reload.
- **`everyAnswerThatRetroIsOnHasTheCreditsAndOffHasNone`**: `UNCHANGED`, `FETCHING` and `NO_WYNNCRAFT_PACK` when on end with ` (Hover for credits)`; `RELOADING` and `UNCHANGED` when off do not mention credits.
- **`partsListsAndTakesAPartOnOrOff`**: The `parts` child.
  - It has a command: a bare `parts` lists them.
  - Its one child is the `part` argument, which has no command.
  - That has the children `on` and `off`, each with a command.
- **`onlyTakesOnePart`**: The `only` child.
  - It has no command.
  - Its one child is the `part` argument, which has a command and no children.
- **`onePartChangesAndTheOthersKeepTheirState`**: `offAfter`, with `HUD` off.
  - `MOBS` going off gives `{HUD, MOBS}`.
  - `HUD` going on gives none.
  - `HUD` going off, and `MOBS` going on, each give `{HUD}`.
- **`anAnswerSaysWhatHappensToTheResources`**: `partsText` with retro on.
  - `RELOADING` adds `. Reloading resources…`.
  - `UNCHANGED` adds the full stop.
  - `NO_WYNNCRAFT_PACK` adds `. It shows once Wynncraft's resource pack has loaded.`
- **`anAnswerWithRetroOffSaysNothingShowsUntilItIsOn`**: `partsText` with retro off and `UNCHANGED` ends `Retro itself is off: /wv retro on shows it.`

### `RetroModeManagerTest`

Test: [`RetroModeManagerTest.java`](../src/test/java/org/wynnvets/retro/RetroModeManagerTest.java) · Subject: [`RetroModeManager`](../src/client/java/org/wynnvets/retro/RetroModeManager.java)

`RetroModeManager` holds the retro mode's state. The suite pins the live flag (which finished reload may say the retro pack is drawn), which report counts as the live one, `isLiveOnWynncraft`, the rule file it keeps for the session, the parts that are on, read outside the game as every part, what turning retro on says about the resources (`enableOutcome`), and when a finished fetch of the old clients' files queues a reload (`reloadAfterFetch`). The setting goes through `VetsConfig` and the latch posts a chat line through Wynntils, so the suite leaves both alone; `RetroPackResourcesTest` reaches the latch through the pack, which swallows that line's failure.

- **`aReloadThatFinishesLateCannotMarkALaterOneLive`**: Two reloads start, and the first finishes after the second has started.
  - After `packWentLive(first)`: `isPackLive()` is false.
  - After `packWentLive(second)`: `isPackLive()` is true.
  - After another `reloadStarted()`: `isPackLive()` is false, since a reload clears it as it starts.
- **`aLivePackIsNotLiveOnWynncraftWhileWynntilsCannotSaySo`**: `isLiveOnWynncraft` is false without a live pack and when Wynntils cannot answer, and throws nothing.
  - With no pack, `isLiveOnWynncraft()` is false.
  - After the pack goes live, `isPackLive()` is true but `isLiveOnWynncraft()` is false: the client has not started, so `onWynncraft()` is false without touching Wynntils, which is not on the test classpath.
- **`theLiveReportIsTheLatestGenerationsOnlyWhileThePackIsLive`**: `liveReport` is the last generation's report while the pack is live, `lastReport` always.
  - Before any generation `liveReport()` is `null`.
  - After `generated(report)`, `lastReport()` is `report` and `liveReport()` is `null`.
  - Once the pack is live, `liveReport()` is `report`.
  - After a new reload starts, `liveReport()` is `null` and `lastReport()` is still `report`.
- **`theRuleFilesAreParsedOnceASession`**: `manifest()` keeps what it parsed.
  - A second `manifest()` is the same object as the first.
  - Its `slotFills()` is not empty: the real files, not the empty stand-in for unreadable ones.
- **`everyPartIsOnWhileTheSettingCannotBeRead`**: `VetsConfig` does not load under JUnit, and that leaves every part on.
  - `partsOn()` equals `RetroPart.all()`.
  - Two calls return the same set: it is parsed once.
  - `isPartOn(WEAPONS)` is true.
- **`newPartsReloadOnlyAChangeOverALoadedRetroPack`**: `partsOutcome`, not latched.
  - A change with a retro pack loaded is `RELOADING`.
  - No change is `UNCHANGED`.
  - A change with retro off and no retro pack is `UNCHANGED`.
  - A change with retro on and no Wynncraft pack is `NO_WYNNCRAFT_PACK`.
  - With retro off and no Wynncraft pack it is `UNCHANGED`: nothing waits for it.
- **`turningRetroOnSaysTheTexturesAreDownloadingOnlyOverWynncraftsPack`**: `enableOutcome(enabled, latched, fetching, reload, wynncraftLoaded)`.
  - `(true, false, true, true, true)` is `FETCHING`: the fetch's end reloads.
  - `(true, false, true, false, false)` is `NO_WYNNCRAFT_PACK`: the fetched textures show only once Wynncraft's pack loads.
  - `(true, true, false, true, true)` is `LATCHED`: a stopped session outranks the reload that drops its empty pack.
  - `(false, true, false, true, true)` is `RELOADING`: off, what stopped it does not matter.
  - `(false, false, false, false, false)` is `UNCHANGED`.
- **`aFetchOfTheOldClientsReloadsOnlyWhatRetroOnOverWynncraftNeeds`**: `reloadAfterFetch(wrote, active, wynncraftLoaded, retroLoaded)`, which says whether the end of a fetch of the old clients' files queues a reload.
  - `(true, true, true, true)` is true: new files the loaded retro pack lacks.
  - `(false, true, true, false)` is true: retro is on with no retro pack yet, and `setEnabled` left its reload to the fetch.
  - `(false, true, true, true)` is false: nothing new over a loaded retro pack.
  - `(true, false, true, true)` is false: retro off or stopped never reloads for it.
  - `(true, true, false, false)` is false: no Wynncraft pack for the retro pack to sit above.
- **`aStoppedSessionAnswersThatWhileRetroIsOn`**: `partsOutcome`, latched.
  - With retro on it is `LATCHED`, even for a change over a loaded pack.
  - With retro off it is `UNCHANGED`.
- **`aPartIsLiveOnlyWhileThePackIsLiveAndThePartIsOn`**: With `hud` off through `setPartsOnForTesting`.
  - With no pack, `isPartLive(WEAPONS)` is false.
  - Once the pack is live, `isPartLive(WEAPONS)` is true.
  - `isPartLive(HUD)` is false.
  - `isPartLiveOnWynncraft(WEAPONS)` is false: Wynntils is not on the test classpath, and nothing is thrown.

### `WynntilsConfigOverridesTest`

Test: [`WynntilsConfigOverridesTest.java`](../src/test/java/org/wynnvets/retro/WynntilsConfigOverridesTest.java) · Subject: [`WynntilsConfigOverrides`](../src/client/java/org/wynnvets/retro/WynntilsConfigOverrides.java), [`WynntilsSettings`](../src/client/java/org/wynnvets/retro/WynntilsSettings.java)

`WynntilsConfigOverrides` switches Wynntils settings while retro is on and puts them back. The suite pins its snapshot as stored in `retroWynntilsSnapshot` (the text form), and what applying and restoring do to a setting, over `FakeSettings` and `FakeSetting`, stand-ins for `WynntilsSettings` and its `Setting`: `FakeSetting` holds a text value (the text `unreadable` reads as nothing) and can refuse to set or to read back, and `FakeSettings` finds settings by `"<feature> <setting>"`, holds a stored snapshot and records what was done in order, each call with the value `Feature setting` then holds (`null` when the fixture has no such setting). `LiveWynntilsSettings` needs Wynntils and is not tested.

- **`applyingSavesThePlayersValueBeforeItChangesAnything`**: `apply` writes the snapshot before it changes the setting, then saves Wynntils' config.
  - A `FakeSetting` holding `players` (set by the player) becomes `retro`.
  - The snapshot decodes to one entry: original `players`, user-edited, applied `retro`.
  - The calls, in order, are `snapshot players` and `save retro`.
- **`aSnapshotThatSurvivedACrashKeepsThePlayersValue`**: When the snapshot already holds the player's value, a setting that already has retro's value is not saved over it.
  - With the setting at `retro` and a snapshot entry (`players`, not edited, `retro`), `apply` leaves the entry as it was.
  - The calls are `snapshot retro` alone: nothing changed, so nothing is saved.
- **`aRowsNewValueKeepsThePlayersSavedValue`**: When the rule file's value changes, the saved player value stays.
  - With the setting at `older` and a snapshot entry (`players`, edited, `older`), `apply` sets `retro`.
  - The entry becomes (`players`, edited, `retro`).
- **`aSettingThisWynntilsLacksKeepsItsEntryWhenApplying`**: A snapshot entry for a setting this Wynntils does not have is kept.
  - With a snapshot entry for `Gone setting` and a row for it, `apply` finds nothing and the entry decodes unchanged.
- **`aValueWynntilsCannotReadIsSkippedAndSavesNothing`**: A row value the setting cannot read is skipped.
  - With the row value `unreadable`, the setting still holds `players` and the snapshot has no entries.
- **`aValueThatDoesNotReadBackIsNotChanged`**: A setting whose new value would not read back as text is never changed, because retro could not put it back.
  - With `roundTrips` false the setting still holds `players` and the snapshot has no entries.
- **`aSettingTheRuleFilesNoLongerChangeIsPutBack`**: A saved setting the rule file no longer lists goes back to the player's value.
  - With the setting at `retro`, an entry (`players`, edited, `retro`) and no rows, `apply` sets `players`.
  - The snapshot is empty afterwards, and the calls are `snapshot players` and `save players`.
- **`aSettingTheRuleFilesNoLongerChangeStaysSavedWhenItCannotBePutBack`**: If that setting cannot be set, its entry stays.
  - With `throwsOnSet` true, the entry (`players`, edited, `retro`) decodes unchanged.
- **`partOwningTheFeature`**: Helper: a `PartFilter` over a `parts` fixture whose `hud` row owns the feature `Feature`, with the given parts on.
- **`aRowIsPassedOnlyWhileThePartOwningItsFeatureIsOn`**: `rowsOn` over `ROW` and a row of a feature no part owns.
  - With every part on, it equals both rows.
  - With `hud` off, it equals the unowned row alone.
- **`aSettingWhosePartGoesOffIsPutBackAndComesBackWithIt`**: `apply` over `rowsOn`, as `/wv retro parts` drives it, on a setting holding `players`.
  - With the part on, the setting holds `retro`.
  - With it off, it holds `players` again.
  - The snapshot is empty.
  - With it on again, it holds `retro`.
  - The snapshot decodes to one entry: original `players`, user-edited, applied `retro`.
  - With it off again, it holds `players`: put back again.
  - `restore` then finds nothing to do, and the snapshot equals `""`: it clears a snapshot with nothing in it.
- **`applyingDoesNothingUntilWynntilsHasItsFeatures`**: Before Wynntils has loaded its features, `apply` touches nothing.
  - With `loaded` false the setting still holds `players` and no snapshot was written.
- **`restoringPutsThePlayersValueBackAndClearsTheSnapshot`**: `restore` sets the saved value, saves Wynntils' config, then clears the snapshot.
  - The setting goes from `retro` to `players`, the snapshot to `""`.
  - The calls are `save players` then `snapshot players`.
- **`restoringResetsASettingThePlayerNeverSet`**: An entry saved as not user-edited is reset, not set.
  - The setting holds `default` and `userEdited()` is false, so Wynntils again leaves it out of its file.
- **`aSettingThePlayerChangedSinceIsLeftAndItsEntryDropped`**: A setting that no longer has retro's value stays as it is.
  - With the setting at `changed by hand`, `restore` leaves it, clears the snapshot, and saves nothing (the only call is the snapshot write).
- **`aSettingThatCannotBeFoundKeepsItsEntry`**: An entry for a setting this Wynntils lacks survives `restore`.
  - The `Gone setting` entry decodes unchanged.
- **`aSettingThatCannotBeSetKeepsItsEntry`**: A setting that throws on set keeps its entry.
  - With `throwsOnSet` true, `restore` leaves the entry (`players`, edited, `retro`).
- **`aSavedValueThatCannotBeReadKeepsItsEntry`**: A saved value the setting cannot read is not set.
  - With the saved value `unreadable`, the setting still holds `retro` and the entry is kept.
- **`restoringDoesNothingWithoutASnapshotOrUntilWynntilsHasItsFeatures`**: `restore` has no effect without a snapshot, or before Wynntils has loaded.
  - With no snapshot, no calls are made.
  - With a snapshot and `loaded` false, the setting still holds `retro` and the entry is kept.
- **`aSnapshotReadsBackAsWritten`**: `SAVED` survives a round trip, and an empty snapshot is `[]`.
  - `decode(encode(SAVED))` equals `SAVED`.
  - `encode(List.of())` equals `"[]"`.
  - `decode("[]")` equals `List.of()`.
- **`noSnapshotReadsAsNone`**: The empty default, or no key at all, is no snapshot.
  - `decode(null)` equals `List.of()`.
  - `decode("")` equals `List.of()`.
- **`anUnreadableSnapshotReadsAsNone`**: A snapshot that cannot be read is dropped (with a warning), not half-read.
  - For each of `{`, `{}`, `[1]` and `[{"feature": "ItemHighlight"}]`: `decode(text)` equals `List.of()`.
- **`aSettingIsNamedAsWynntilsConfigCommandNamesIt`**: A setting's key is its feature, a space and its setting.
  - `SAVED.get(0).key()` equals `"ItemHighlight highlightTexture"`.

## `org.wynnvets.retro.manifest`

### `AssetSectionsTest`

Test: [`AssetSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/AssetSectionsTest.java) · Subject: [`AssetSections`](../src/client/java/org/wynnvets/retro/manifest/AssetSections.java), [`Recipe`](../src/client/java/org/wynnvets/retro/manifest/Recipe.java)

The parser's reading of `AssetSections`: the image edits, copies, recipes, blank textures, Wynntils textures and language, on small fixtures.

- **`imageEditsReadTheirFillsInOrder`**: Two fills for `minecraft:gui/container/inventory`, one in block style and one in flow style.
  - `imageEdits().get("minecraft:gui/container/inventory")` equals `[Fill(Rect(97, 17, 74, 36), 172, 17, {0xC6C6C6, 0x8B8B8B}), Fill(Rect(76, 61, 18, 18), 0, 0, {0x373737})]`.
- **`aMalformedImageEditFailsTheParse`**: Starting from the valid fill `{fill: [1, 1, 2, 2], sample: [0, 0], palette: ['#C6C6C6']}` under `'minecraft:gui/x'`.
  - Each of these variants throws `IllegalArgumentException` (7 assertions): a three-number `fill`; a negative coordinate; a zero width; a non-integer `2.5`; a one-number `sample`; an empty `palette`; no `palette`.
  - The key `'minecraft:gui/.*'` throws `IllegalArgumentException`: a key is an id, not a pattern.
  - The valid fill parses: `imageEdits().size()` equals 1.
- **`wynncraftCopiesWriteOnlyIntoVetsmod`**: A copy anywhere but vetsmod's namespace would hide a texture of Minecraft's or Wynncraft's own.
  - For `'vetsmod:gui/sprites/tooltip/legacy_frame': 'minecraft:gui/sprites/tooltip/unique_frame'`: `wynncraftCopies()` equals that one entry.
  - The key `'minecraft:gui/sprites/tooltip/frame'` throws `IllegalArgumentException`.
  - The original `'minecraft:gui/(a|b)'` throws `IllegalArgumentException`: it is an id, not a pattern.
- **`aRecipeHasAHueOfOrAScaleFromNotBoth`**: A recipe is `hue_of` or `scale_from`; the source copy that names it takes the matching recolour.
  - With a `hue_of` recipe `a` and a `scale_from` recipe `b`, each used by a `source_copies` row, `copyHueOnly(manifest)` equals `{vetsmod:item/retro/a}`.
  - A recipe with both `hue_of` and `scale_from` throws `IllegalArgumentException`.
- **`hueOfRefusesAColourWithoutOneStrongestChannel`**: A `hue_of` colour whose strongest channel is not one is refused by the parse.
  - For `#808080`, `#808000`, `#008080`, `#800080` and `#000000`, `parse` throws `IllegalArgumentException` whose message contains `recipes: 'a'` and `strongest`.
- **`aSourceCopyPicksItsRecolourByItsRecipe`**: `SourceCopy.recolour()` is the recipe's recolour for the row's colour, and null for a plain copy.
  - `SourceCopy.of(art).recolour()` is `null` and its `source()` is the art.
  - A multiply recipe gives `Recolours.tint(colour)`, a scale recipe `Recolours.scale(from, colour)` and a hue recipe `Recolours.hueOnly(from, colour)`, each equal pixel for pixel on a probe.
  - The hue recipe's recolour of `0xFF402010`, whose strongest channel is not `from`'s (`0x102030`), equals `0xFF402010`: a pixel off the recipe's hue is left as it is, which a scale would not leave.
- **`aScaleOrMultiplyRecipeLeavesTheArtsOutlineAndAHueRecipePassesOverGrey`**: A near-grey dark pixel is the art's outline: the multiply and scale recipes leave it, and a hue recipe does not touch grey at all; a lighter grey is dyed.
  - For a multiply, a scale (`0xD8D8D8`) and a hue (`0x345FDA`) recipe, `recolour(0x6CB0F0)` of `0xFF353535` equals `0xFF353535`.
  - A lighter grey, `0xFF808080`, comes out as `Recolours.tint(colour)` for the multiply recipe and `Recolours.scale(main, colour)` for the scale recipe.
- **`blankTexturesAreIdsAndAPatternFailsTheParse`**: A row parses to its id, and a pattern throws `IllegalArgumentException`.
- **`aSourceCopyCanCarryATint`**: A `source_copies` row may be a mapping that names a recipe and a colour.
  - With the recipe `g: {art: 'minecraft:block/g'}` and the rows `'vetsmod:block/retro/g': {g: '#48B518'}` and `'vetsmod:block/retro/p': 'minecraft:block/p'`: `copySources` equals `{vetsmod:block/retro/g: minecraft:block/g, vetsmod:block/retro/p: minecraft:block/p}`.
  - `copyTints` equals `{vetsmod:block/retro/g: 0x48B518}`, and `copyFroms` is empty.
  - With `scale_from: '#102030'` on the recipe, `copyFroms` equals `{vetsmod:block/retro/g: 0x102030}`.
  - A row of `{source: 'minecraft:block/g'}`, `{tint: '#48B518'}`, `{g: '#48B518', tint: '#48B518'}`, `{g: 'green'}` or `{}` throws `IllegalArgumentException`, and so does a recipe with `scale_from: 'green'`.
- **`sourceCopiesWriteOnlyIntoVetsmod`**: A copy of a source's texture anywhere but vetsmod's namespace would hide a texture of Minecraft's or Wynncraft's own. The rows `'vetsmod:block/retro/b': 'minecraft:block/b'` then `'vetsmod:block/retro/a': 'minecraft:entity/chest/normal'`.
  - The entries of `sourceCopies()` equal those two, in file order.
  - The key `'minecraft:block/b'` throws `IllegalArgumentException`.
  - The original `'minecraft:block/(a|b)'` throws `IllegalArgumentException`: it is an id, not a pattern.
  - An empty original throws `IllegalArgumentException`: nothing to copy.
- **`wynntilsTexturesAreBlankOrFramesAndWriteOnlyIntoWynntils`**: `emerald_count_background: blank`, and `quick_jump_button` with a flow-style frame and a block-style frame with a region.
  - `wynntilsTextures().get("wynntils:ui_components/emerald_count_background")` equals `List.of()`: blank.
  - `wynntilsTextures().get("wynntils:ui_components/quick_jump_button")` equals `[Frame("minecraft:gui/sprites/widget/button", null, 3), Frame("minecraft:gui/demo_background", Rect(0, 0, 248, 166), 4)]`.
  - Each of these rows throws `IllegalArgumentException` (6 assertions): `'minecraft:gui/x': blank` (not the `wynntils` namespace); `'wynntils:x': []` (no frames); `'wynntils:x': transparent`; a frame with no `source`; a frame with no `border`; a frame with `border: -1`.
- **`langReadsItsLocalesAndStringsInOrder`**: `locales: ['en_us', 'en_gb']` and the strings `menu.game` then `container.inventory`.
  - `lang().locales()` equals `["en_us", "en_gb"]`.
  - The keys of `lang().strings()` equal `["menu.game", "container.inventory"]`, in file order.
  - `locales: ['en US']` throws `IllegalArgumentException`: not a file name.
  - `strings: {'menu.game': ''}` throws `IllegalArgumentException`: an empty string.

### `ManifestParserTest`

Test: [`ManifestParserTest.java`](../src/test/java/org/wynnvets/retro/manifest/ManifestParserTest.java) · Subject: [`RetroManifest`](../src/client/java/org/wynnvets/retro/manifest/RetroManifest.java), [`ManifestYaml`](../src/client/java/org/wynnvets/retro/manifest/ManifestYaml.java)

`RetroManifest`'s parser on small fixtures fed through `ManifestFixtures.parse`. The suite pins what every section's mapping must satisfy (one document, no repeated keys, rows in file order, patterns that compile and are not empty, entries of the right shape), the empty manifest and its immutability, and the Wynntils settings. Each family's own rows are `TextureSectionsTest`'s, `ModelSectionsTest`'s, `AssetSectionsTest`'s, `StackSectionsTest`'s and `ScreenSectionsTest`'s.

- **`aRepeatedSectionFailsTheParse`**: A section named twice in one mapping makes `parse` throw `YAMLException` instead of letting the second list replace the first, and nothing from that document loads.
  - Parsing a fixture with `definitions: - "^FirstProbe$"` followed by a second `definitions: - "^SecondProbe$"` throws `YAMLException`
  - Afterwards `ItemDefinitions.isLegacy("FirstProbe")` and `ItemDefinitions.isLegacy("SecondProbe")` are both false
- **`aRepeatedRowFailsTheParse`**: A repeated key inside a section fails the parse too, in either file.
  - Parsing `aliases` with the key `'minecraft:block/a'` twice throws `YAMLException`.
  - Parsing an ingredients fixture with `gold_nugget` twice throws `YAMLException`.
- **`aSecondDocumentFailsTheParse`**: A `---` separator fails the parse.
  - Parsing two documents, each with a `same_name` section, throws `YAMLException`.
- **`anUnknownSectionIsIgnored`**: A misspelt `same_nmae` section is dropped while `same_name` still loads.
  - `manifest.sameName().size()` equals 1.
  - `manifest.sameName().get(0).pattern()` equals `"minecraft:block/.*"`.
- **`emptyFilesGiveAnEmptyManifest`**: `RetroManifest.empty()`, the manifest of two empty inputs that `RetroModeManager.manifest()` falls back to, has every list and map empty.
  - `parts().parts()`, `sources()`, `keepWynncraft()`, `tints()`, `aliases()`, `sameName()`, `layerGroups()`, `itemModels()`, `potions()`, `equipment()`, `recipes()`, `imageEdits()`, `wynncraftCopies()`, `sourceCopies()`, `wynntilsTextures()`, `gearBoxIcons()`, `accessoryTiers().tiers()`, `lang().locales()`, `lang().strings()`, `ingredients()`, `screens().slotFills()` and `wynntilsConfig()` are each empty (22 assertions).
- **`anEmptyPatternIsIgnored`**: An empty and a null `same_name` entry, an empty alias key and an empty ingredient stem are dropped.
  - `manifest.sameName().size()` equals 1: the section's `'minecraft:block/.*'` entry still loads.
  - `manifest.aliases()` is empty.
  - `manifest.models().ingredients()` is empty.
- **`aBadOrUnquotedColourFailsTheParse`**: A colour must be a quoted `'#RRGGBB'`. Unquoted, `#A06540` is a YAML comment, which leaves the key empty, so a present but empty `tint` fails too.
  - For each tint `'A06540'`, `'#A0654'`, `'#A06540FF'`, `red` and `#A06540` (unquoted): the `tints` row `'minecraft:block/x'` throws `IllegalArgumentException`.
  - The `potions` family `x: {colour: '00AA00'}` throws `IllegalArgumentException`.
  - The family `x: {colour: #00AA00` (unquoted, so empty) throws `IllegalArgumentException`.
  - The family `x: empty` throws `IllegalArgumentException`: every potion row is a mapping with a liquid's colour.
- **`aRowKeyItsSectionDoesNotHaveFailsTheParse`**: A misspelt or foreign key in a row fails the parse, whichever section the row is in.
  - Over seventeen rows (a `strenght` in a tint, a `note` in an item model, a `colour` in an image edit, a `huo_of` in a recipe, an `avomood` in a potion, a `from` in a content book state, a `regoin` in a Wynntils texture, `string` for `strings` in `lang`, extras in `stack_models`, `outlined_icons`, `accessory_tiers`, `slot_fills` and `slot_values`), `parse` throws `IllegalArgumentException` whose message contains `unknown key`.
- **`wynntilsConfigReadsFeatureSettingAndValueInFileOrder`**: Two `ItemHighlight` settings and one `CustomPlayerListOverlay` setting.
  - `wynntilsConfig()` equals `[WynntilsSetting(ItemHighlight, highlightTexture, boxTransparent), WynntilsSetting(ItemHighlight, hotbarHighlightEnabled, false), WynntilsSetting(CustomPlayerListOverlay, userEnabled, false)]`.
  - For each of a feature name with a space, a setting name with a space, a feature with no settings (`{}`), an unquoted `false` and an empty value: parsing it throws `IllegalArgumentException`.
- **`theManifestIsImmutable`**: The record's lists, a source row's order and the maps reject changes.
  - `manifest.sameName().add(...)` throws `UnsupportedOperationException`.
  - `manifest.sources().get(0).order().add(RetroSource.PROGRAMMER_ART)` throws `UnsupportedOperationException`.
  - `manifest.tints().add(...)` throws `UnsupportedOperationException`.
  - `manifest.equipment().add(...)` throws `UnsupportedOperationException`.
  - `manifest.models().ingredients().put("a", "b")` throws `UnsupportedOperationException`.
  - `manifest.assets().imageEdits().put("a", List.of())` throws `UnsupportedOperationException`.
  - `manifest.assets().sourceCopies().put("a", SourceCopy.of("b"))` throws `UnsupportedOperationException`.
  - `manifest.gearBoxIcons().put("a", new GearBoxIcon("b", 1))` throws `UnsupportedOperationException`.
  - `manifest.lang().strings().put("a", "b")` throws `UnsupportedOperationException`.
  - `manifest.slotFills().add(new SlotFill.PlayerSlots())` throws `UnsupportedOperationException`.
  - `manifest.wynntilsConfig().add(new WynntilsSetting("a", "b", "c"))` throws `UnsupportedOperationException`.
- **`aGroupThePatternLacksFailsTheParse`**: A `$n` whose group the pattern lacks, a named group reference and a trailing backslash each fail the parse, since `Matcher.appendReplacement` would otherwise throw at decision time, inside a reload; `$0` is accepted.
  - The alias `'minecraft:block/a_(\d)'` → `'minecraft:block/$2'` throws `IllegalArgumentException`.
  - The `item_models` row `'minecraft:item/wynn/(\w+)'` with texture `'minecraft:item/$2'` throws `IllegalArgumentException`.
  - The alias `'minecraft:block/(?<n>a)'` → `'minecraft:block/${n}'` throws `IllegalArgumentException`.
  - The alias target `'minecraft:block/a\'`, ending in a backslash, throws `IllegalArgumentException`.
  - For the alias `'minecraft:block/(a)_(\d)'` → `'minecraft:block/$2$1$0'`, `manifest.aliases().get(0).target()` equals `"minecraft:block/$2$1$0"`.
- **`aReplacementWithoutItsNamespaceFailsTheParse`**: An alias target, an `item_models` texture and an ingredient's model must start with a literal namespace; `keep` is the one exception.
  - The alias target `'block/stone'` throws `IllegalArgumentException`.
  - The alias target `'$1:block/stone'` throws `IllegalArgumentException`: the namespace must be literal.
  - The `item_models` texture `'item/stick'` throws `IllegalArgumentException`.
  - The ingredient `gold_nugget: 'item/gold_nugget'` throws `IllegalArgumentException`.
  - For `gold_nugget: 'minecraft:item/gold_nugget'` and `ram_horn: keep`, `manifest.models().ingredients()` equals `{gold_nugget: "minecraft:item/gold_nugget", ram_horn: RetroManifest.KEEP}`.
- **`aBadRegexFailsTheParse`**: An unclosed group fails the parse.
  - Parsing `keep_wynncraft` with `'minecraft:block/(tripwire'` throws `PatternSyntaxException`.
- **`anEntryOrSectionOfTheWrongShapeFailsTheParse`**: Each of these throws `IllegalArgumentException` (5 assertions): a `same_name` entry YAML reads as the number `1`; `same_name` written as a mapping; `aliases` written as a list; an ingredient stem YAML reads as the number `1234`; and a document that is a list rather than a mapping of sections.

### `ModelSectionsTest`

Test: [`ModelSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ModelSectionsTest.java) · Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java), [`ItemTables`](../src/client/java/org/wynnvets/retro/manifest/ItemTables.java)

The parser's reading of `ModelSections` and `ItemTables`: the item models, equipment and potion rows, the tables and the order of a table's rows against the item models', on small fixtures. An `item_models` row with a key it does not use is `ManifestParserTest#aRowKeyItsSectionDoesNotHaveFailsTheParse`'s.

- **`aPlainStringItemModelRowIsATextureHeldFlat`**: A string value is a texture, held flat, and must be a full id with only groups the pattern has.
  - `'minecraft:item/wynn/(\w+)': 'minecraft:item/$1'` parses to texture `minecraft:item/$1`, parent `ParentKind.GENERATED` and no model.
  - `'item/stick'`, `'minecraft:item/$2'`, `''` and `5` each throw `IllegalArgumentException`.
- **`itemModelRowsReadAModelInPlaceOfATextureAndParent`**: The row `'minecraft:item/wynn/(\w+)'` with `model: 'minecraft:item/leather_$1'`.
  - `row.model()` equals `"minecraft:item/leather_$1"`.
  - `row.texture()` is null.
  - `row.parent()` is null.
  - Under `'minecraft:item/wynn/(x)'`, each of these rows throws `IllegalArgumentException` (5 assertions): a model with a texture; a model with a parent; `'item/stick'`, with no namespace; `'minecraft:item/$2'`, a group the pattern lacks; an empty model.
- **`equipmentRowsReadAVanillaAssetOrKeepInFileOrder`**: `'minecraft:hidden': keep` then `'minecraft:(pale_)?(iron|gold)': 'minecraft:$2'`.
  - The rows' patterns equal `["minecraft:hidden", "minecraft:(pale_)?(iron|gold)"]`.
  - The first row's `target()` equals `RetroManifest.KEEP`.
  - The second's equals `"minecraft:$2"`.
  - Each of `'minecraft:a': 'iron'` (no namespace), `'minecraft:(a)': 'minecraft:$2'` (a group the pattern lacks) and `'minecraft:a': ''` throws `IllegalArgumentException`.
- **`potionRowsReadALiquidColourInFileOrder`**: The `potions` families `mana: {colour: '#385DC6'}` and `dexterity: {colour: '#ffff55', avomod: potion_sp_dexterity}`, under `ManifestFixtures.POTION_RECIPE`.
  - `potions().size()` equals 3: a family with an `avomod` model makes a second row.
  - `potions().get(0).liquid()` equals `vetsmod:item/retro/potion/mana` and `get(1).liquid()` equals `vetsmod:item/retro/potion/dexterity`; their copies take `0x385DC6` and `0xFFFF55`: either case.
  - `get(0).models().pattern()` equals `minecraft:item/wynn/potion/mana_(empty|half|full)`, and `get(2).models().pattern()` equals `avomod2:item/potion_sp_dexterity`, with `get(1)`'s liquid: a family's Avomod model takes its colour.
  - A family with no `potion_overlay` recipe throws `IllegalArgumentException`.
  - A family with `avomod: 'a.*'` (a pattern), or with no `colour`, throws `IllegalArgumentException`, and so does a family named `mana_(a|b)`: a family is a name, not a pattern.
- **`anUnknownOrMissingParentFailsTheParse`**: An `item_models` row needs a `parent` of `handheld`, `handheld_rod`, `bow` or `generated`.
  - A row with `parent: held` throws `IllegalArgumentException`.
  - A row with no `parent` throws `IllegalArgumentException`.
- **`aMalformedTableFailsTheParse`**: `materials`, `recipes` and `content_book_activities` refuse what they cannot make rows of.
  - A family without `models`, with an unknown recipe, with a name under two headings, or whose name is not a lower-case word, a bad colour or a prefix with a group each throw `IllegalArgumentException`.
  - So do a recipe named `vanilla` (a family's own key), a recipe without `art`, a table copy a `source_copies` row repeats, and a content book table without `models` or whose state names a `scale_from` without a colour.
- **`aTablesRowsComeBeforeItemModelsOwn`**: A `materials` row beats an `item_models` pattern that also matches.
  - With `'minecraft:item/.*'` in `item_models` and a family `f` drawing `minecraft:item/x` for `f_x`, `itemStub("minecraft:item/f_x")` equals `TintProof("minecraft:item/x", GENERATED, ITEMS)`.

### `PartSectionsTest`

Test: [`PartSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/PartSectionsTest.java) · Subject: [`PartSections`](../src/client/java/org/wynnvets/retro/manifest/PartSections.java)

The parser's reading of `PartSections`, on small fixtures. An empty file's lack of rows is `ManifestParserTest#emptyFilesGiveAnEmptyManifest`'s.

- **`aRowReadsItsAboutItsPatternsAndItsFeatures`**: A `weapons` row with every key.
  - `part()` equals `WEAPONS`.
  - `about()` equals `Weapons`.
  - The first of `textures()` has the pattern `minecraft:a/.*`.
  - The patterns of `models()` equal `["minecraft:b/.*", "minecraft:c"]`, in file order.
  - `wynntils()` equals `{Feature}`.
- **`onlyAboutIsRequiredAndTheRowsKeepTheirOrder`**: `hud` then `blocks`, each with only `about`.
  - The keys equal `[HUD, BLOCKS]`.
  - `hud`'s `textures()` is empty.
  - `hud`'s `wynntils()` is empty.
- **`aMalformedRowFailsTheParse`**:
  - For each of a name that is no part, an upper-case one, no `about`, an unknown key, an empty feature, and `models` that is not a list: the parse throws `IllegalArgumentException`.
  - A pattern that does not compile throws `PatternSyntaxException`.

### `RetroPartTest`

Test: [`RetroPartTest.java`](../src/test/java/org/wynnvets/retro/manifest/RetroPartTest.java) · Subject: [`RetroPart`](../src/client/java/org/wynnvets/retro/manifest/RetroPart.java)

`RetroPart` names the parts of retro, and holds the stored form of those turned off, `retroPartsOff`. The suite pins the names' lookup and the stored form's round trip.

- **`aPartIsFoundByItsExactName`**:
  - `fromYaml("gear_boxes")` equals `GEAR_BOXES`.
  - `fromYaml("player_list")` equals `PLAYER_LIST`.
  - `fromYaml("GEAR_BOXES")`, `fromYaml("nope")` and `fromYaml(null)` are null.
- **`aPartIsFoundByWhatAPlayerSpells`**:
  - `fromName("GEAR_Boxes")` equals `GEAR_BOXES`.
  - `fromName(" hud ")` equals `HUD`.
  - `fromName("nope")` is null.
- **`namesAreJoinedInDeclarationOrder`**:
  - `names([GEAR_BOXES, BLOCKS], ", ")` equals `blocks, gear_boxes`.
  - `names` of none equals `""`.
- **`theStoredPartsReadBackAsWritten`**: `{HUD, BLOCKS, GEAR_BOXES}`.
  - `formatOff` equals `blocks,gear_boxes,hud`, in declaration order.
  - `parseOff` of that equals the set.
- **`noneStoredIsEveryPartOn`**:
  - `formatOff` of none equals `""`.
  - `parseOff("")` is empty.
  - `parseOff(null)` is empty.
  - `allBut(parseOff(""))` equals `all()`.
- **`aNameThisClientDoesNotKnowIsIgnoredSoADowngradeSurvives`**: `parseOff("from_a_newer_client, hud ,,MOBS")` equals `{HUD, MOBS}`.
- **`takingPartsLeavesTheRest`**: `allBut({WEAPONS})`, which is unmodifiable, as `partsOn()` shares it.
  - It equals `EnumSet.complementOf(EnumSet.of(WEAPONS))`.
  - `clear()` on it throws `UnsupportedOperationException`.

### `ScreenSectionsTest`

Test: [`ScreenSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ScreenSectionsTest.java) · Subject: [`ScreenSections`](../src/client/java/org/wynnvets/retro/manifest/ScreenSections.java)

The parser's reading of `ScreenSections`: the container and glyph titles, the slot fills (their slots, `glass` and `open`) and values and the hidden inventory effects, on small fixtures.

- **`aSlotFillFallbackIsTrueOrFalse`**: `fallback` takes a boolean, not a string.
  - `{title: 'a', slots: all, fallback: 'yes'}` throws `IllegalArgumentException`.
- **`glyphTitlesAreKeyedByCodePointAndAMalformedOneFailsTheParse`**:
  - `'E006': 'Merchant'` gives `{0xE006: "Merchant"}`.
  - A key that is not a glyph, and a row with no title, each throw `IllegalArgumentException`.
- **`containerTitlesReadATitleOrKeepInFileOrder`**: `'AccountBankContainer': 'Account Bank'` then `'Blacksmith.*': keep`.
  - `containerTitles()` has 2 rows.
  - The first row's pattern is `AccountBankContainer`.
  - Its title is `Account Bank`.
  - The second row's title is `RetroManifest.KEEP`.
  - `'X': ''` throws `IllegalArgumentException`: an empty title.
- **`slotFillsReadPlayerAndContainerRows`**: `{player: wynntils}`, `{container: 'TradeMarketContainer', rows: [5], glass: gray}`, `{container: 'BankContainer', slots: outside_bounds}`, a title row with columns, a slot and a range, `{container: 'Sell', slots: all, except: [22, '28-29'], glass: clear, open: true}` and `{title: '.*', slots: all, unless: 'Chest|.+Bank'}`.
  - `slotFills()` with `ManifestFixtures.withoutPatterns` applied equals `[PlayerSlots(), ContainerSlots(rows {5}, glass gray), ContainerSlots(outsideBounds true), ContainerSlots(cols {0, 8}, slots {3, 45, 46, 47}), ContainerSlots(all true, except {22, 28, 29}, glass clear, open true), ContainerSlots(all true)]`, every other set empty, `unless` null and `fallback` false: the range `'45-47'` is inclusive, and so is `except`'s `'28-29'`.
  - A row that names no `glass` has `"white"` and one that names no `open` has `open` false: only the Trade Market row (`gray`) and the `Sell` row (`clear`, open) name them.
  - The Trade Market row's `containers()` pattern is `TradeMarketContainer`, its `titles()` and `unless()` are null.
  - The title row's `containers()` is null and its `titles()` pattern is `.+ Rewards`.
  - The last row's `unless()` pattern is `Chest|.+Bank`.
- **`aMalformedSlotFillFailsTheParse`**: Twenty-four malformed rows each fail the parse with `IllegalArgumentException`.
  - For each of `{player: everyone}`, `{player: wynntils, rows: [1]}`, `{rows: [1]}` (neither a container nor a title), `{container: 'A', title: 'B', rows: [1]}` (both), `{container: 'A'}` (no slots), `{container: 'A', rows: [6]}`, `{container: 'A', cols: [9]}`, `{container: 'A', slots: [90]}`, `{container: 'A', slots: ['53-45']}` (a backward range), `{container: 'A', slots: some}`, `{container: 'A', slots: all, unless: '('}` (a bad pattern), `{container: 'A', slots: ['4 5']}`, `{container: 'A', slots: everything}`, `{container: 'A', row: [1]}` (an unknown key), `{container: 'A(', rows: [1]}` (a bad pattern), `{container: 'A', except: [1]}` (an exception but no slots), `{container: 'A', slots: all, except: [90]}`, `{container: 'A', slots: all, except: everything}`, `{player: wynntils, except: [1]}` (a player row takes no other key), `{player: wynntils, glass: gray}` (nor a glass), `{container: 'A', rows: [1], glass: grey}`, `{container: 'A', rows: [1], glass: tinted}` (neither is a glass colour), `{container: 'A', rows: [1], glass: [gray]}` (a list) and `{container: 'A', rows: [1], open: 'yes'}` (a string, not a boolean): parsing `slot_fills` with it throws `IllegalArgumentException`.
- **`hiddenInventoryEffectsArePatterns`**: One pattern, kept as written.
  - The patterns of `hiddenInventoryEffects()` equal `["minecraft:(haste|speed)"]`.
- **`aSlotValueRowNamesAContainerAnItemAndALoreGroup`**: `{container: 'A', name: 'B', lore: 'c (d)'}` parses to those three.
  - A row missing the container, the name or the lore, one whose lore pattern has no group, and one with an extra `slot` key each throw `IllegalArgumentException`.

### `ShippedAssetsTest`

Test: [`ShippedAssetsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedAssetsTest.java) · Subject: [`AssetSections`](../src/client/java/org/wynnvets/retro/manifest/AssetSections.java)

The shipped asset rows against the client jar: the source copies and recipes, the image edits, the Wynntils frames and the language.

- **`oilsAndGemsTakeAHueRecipeAndIngotsDoNot`**: An oil's or a gem's copy dyes only its own hue; an ingot's does not.
  - `copyHueOnly(manifest)` of the real file holds `material/oil_salmon`.
  - It holds `material/gem_dernic`.
  - It does not hold `material/ingot_cobalt`.
- **`aRecipeGivesItsArtInAColourFromOneLine`**: The shipped `bucket` recipe dyes the water of the water bucket and nothing else.
  - `bucket.recolour(0x7E9A50)` of the water pixel `0xFF345FDA` equals `0xFF7E9A50`.
  - Of the rim `0xFF808080` it equals `0xFF808080`: the bucket stays a bucket.
- **`everyRecipeIsUsed`**: Every shipped recipe is the recipe of at least one `source_copies` row (the tables' copies included), so none is dead.
  - For each name in `assets().recipes()`, the recipe is among the recipes of `assets().sourceCopies()`.
- **`theGreyPlantsAreBakedGreen`**: `block/vine`, `fern`, `large_fern_top`, `short_grass`, `lily_pad`, `grass_block_top` and `grass_block_side_overlay` are grey and take their colour from the vanilla item's definition or the biome; Wynncraft's items are potions, whose white tint leaves them grey.
  - `copyTints(manifest)`, of the copies under `vetsmod:block/retro/green/` by name, equals vine `0x48B518`, lily_pad `0x71C35C`, and `0x7CBD6B` for the other five: vanilla's constants, and `colormap/grass.png` at (127, 127).
  - Each of those copies is of `minecraft:block/<name>`.
  - `model("vetsmod:item/retro/arable_chunk")`'s `top` and `overlay` are tinted copies. Which items draw each copy is `ShippedItemModelsTest`'s (`PINNED_MODELS` and `everyPlantIngredientFallsThroughToItsGreenCopy`).
- **`everyOverhealthHeartIsACopyOfVanillasHeartOfItsFill`**: For each of `OVERHEALTH_COLOURS` and each fill, the copy's source at `overhealthTexture(colour, fill)` is `minecraft:gui/sprites/hud/heart/<fill>`, so `RetroHud`'s sprites exist.
- **`theSourceCopiesAreTheKeysHookAndTheGearBoxesChest`**: `block/tripwire_hook` is kept (its blockstate draws a blank, and Wynncraft ships no such texture, so it stays today's vanilla hook), so the keys draw a copy of the 2013 one; the chest is an entity texture, which no item atlas takes, so the gear boxes' chest model draws a copy in the blocks atlas.
  - The copies' sources map `vetsmod:block/retro/tripwire_hook` to `minecraft:block/tripwire_hook` and `vetsmod:block/retro/chest` to `minecraft:entity/chest/normal`.
  - `decide("minecraft:block/tripwire_hook", EVERYTHING_BLANK)` equals `Keep(KEEP_WYNNCRAFT)`: the hook a stub could not draw from its own id.
  - For each copy: `textureInClientJar(original)` is true and, outside `vetsmod:gui/sprites/`, `Atlas.of(copy)` is present: a stub can draw it from an atlas.
  - `sourceOrder("minecraft:block/tripwire_hook")` and `sourceOrder("minecraft:entity/chest/normal")` each equal `sourceOrder("minecraft:block/stone")`, the order any block or entity texture reads its sources in (the old clients, Vanilla Tweaks, Programmer Art, vanilla), whatever the shipped list is.
- **`everyImageEditFitsItsVanillaTextureAndPassesItsGuard`**: The client jar has the textures the edits are written for (Programmer Art has no container textures, and the GUI reads vanilla only), so a rectangle the guard would refuse in game fails here first.
  - `RetroManifest.load().assets().imageEdits()` is not empty.
  - For each edited texture: `decide(texture, CLIENT_JAR)` equals `Copy(texture, VANILLA)`, so the edits apply.
  - For each fill: its sample lies inside `texture(id)`.
  - The rectangle's right edge is within the width.
  - Its bottom edge is within the height.
  - For each pixel in the rectangle: its alpha is `0xFF`.
  - Its RGB is in the fill's palette.
- **`theInventoryLosesItsCraftingGridAndOffhandToThePanelGrey`**: `InventoryMenu`'s 2x2 grid starts at (98, 18), its result slot is at (154, 28) and its offhand slot at (77, 62); each slot is drawn one pixel out on every side.
  - The rects of the inventory's fills equal `[Rect(97, 17, 74, 36), Rect(76, 61, 18, 18)]`.
  - For each fill: the jar texture's `getRGB` at its sample equals `0xFFC6C6C6`, the panel grey.
  - Its palette equals `0xC6C6C6`, `0x8B8B8B`, `0x373737` and the RGB of `VanillaGuiColors.SLOT_HIGHLIGHT`: the guard allows the panel and the slots.
- **`theCopiesAreTheLegacyBorderAndTheContainerBackgrounds`**: The tooltip alias turns the unique style vanilla; its copy keeps it as `vetsmod:legacy`. `same_name` turns the chest, hopper and horse screens vanilla; a container that keeps Wynncraft's label is drawn on the copy of its own. The inventory screen is always retro's, so its texture needs no copy.
  - `wynncraftCopies()` equals `{vetsmod:gui/sprites/tooltip/legacy_background: minecraft:gui/sprites/tooltip/unique_background, vetsmod:gui/sprites/tooltip/legacy_frame: minecraft:gui/sprites/tooltip/unique_frame, vetsmod:gui/container/wynncraft/generic_54: minecraft:gui/container/generic_54, vetsmod:gui/container/wynncraft/hopper: minecraft:gui/container/hopper, vetsmod:gui/container/wynncraft/horse: minecraft:gui/container/horse, vetsmod:item/retro/tier_tag: wynntils:ui_components/sprites/highlight_tag}`.
  - For each original but Wynntils' tag: `decide(original, CLIENT_JAR)` is a `TextureDecision.Copy`, so a rule replaces it and only the copy keeps Wynncraft's. Nothing replaces the tag: its copy is there to reach the items atlas.
- **`theRaptorAndWyvernSaddlesAreRecolouredFromTheLeather`**: The leather's colour is in both art sources, so the copy comes out the same from either.
  - For `vetsmod:item/retro/saddle_red` (tint `0xC8241C`) and `saddle_white` (tint `0xE9E9E9`): `sourceCopies()` maps it to `minecraft:item/saddle`, `copyFroms(manifest)` to `0xDA662C` and `copyTints(manifest)` to that tint.
- **`theHorseWhistleIsLeatherHorseArmourInVanillasColour`**: Vanilla's art is grey and its item definition dyes it: a white stack would leave it grey, so the dyed layer is a copy baked in that colour, under vanilla's undyed overlay.
  - `sourceCopies()` maps `vetsmod:item/retro/leather_horse_armor_dyed` to `minecraft:item/leather_horse_armor`.
  - `copyTints(manifest)` of that copy equals `0xA06540`.
  - `model("vetsmod:item/retro/leather_horse_armor")`'s `layer0` equals `vetsmod:item/retro/blank`, `layer1` that copy, and `layer2` `minecraft:item/leather_horse_armor_overlay`.
- **`theAbilityShardIsALingeringPotionInItsNamesColour`**: A shard's stack is white, which would leave vanilla's liquid pale, so its liquid is a copy baked in the colour of the shard's name.
  - `sourceCopies()` maps `vetsmod:item/retro/ability_shard_liquid` to `minecraft:item/potion_overlay`.
  - `copyTints(manifest)` of that copy equals `0x82EFF4`.
  - `model("vetsmod:item/retro/ability_shard")`'s `layer0` equals `vetsmod:item/retro/blank`, `layer1` that copy, and `layer2` `minecraft:item/lingering_potion`.
- **`everyWynntilsFrameStretchesAVanillaTextureItFits`**:
  - `wynntilsTextures().get("wynntils:ui_components/emerald_count_background")` equals `List.of()`: blank.
  - The `quick_jump_button` row has 2 frames: normal over hovered.
  - For each frame of each row: `firstSourceWith(frame.source(), CLIENT_JAR)` equals `VANILLA`.
  - Its region (the whole `texture(source)` when it has none) ends within the source's width.
  - It ends within the source's height.
  - Its width is more than twice the border.
  - Its height is more than twice the border.
- **`theLangSectionRestoresVanillasStringsInWynncraftsLocales`**: Wynncraft pack `a43ae4e6` overrides five English locales and blanks or renames these strings; the values must be vanilla's `en_us` ones, read from the client jar's `assets/minecraft/lang/en_us.json` (whose stream is not null).
  - `lang().locales()` equals `["en_us", "en_gb", "en_ca", "en_au", "en_nz"]`.
  - The keys of `lang().strings()` equal `{container.inventory, menu.returnToGame, menu.game}`.
  - For each string: its value equals vanilla's value for its key.
  - `lang().strings()` has no `container.crafting`: the inventory has no crafting grid.

### `ShippedBundledArtTest`

Test: [`ShippedBundledArtTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedBundledArtTest.java) · Subject: the art under [`retro/vanilla_tweaks`](../src/client/resources/retro/vanilla_tweaks), against [`retro.yml`](../src/client/resources/retro.yml)

The jar bundles Vanilla Tweaks' art, against the shipped rules: each texture is one this game has and one the retro pack draws from its bundle, so nothing ships unused. vetsmod's own art, the main menu's panorama, is downloaded and not bundled, so it is `ShippedPanoramaTest`'s. The suite walks each bundle's textures on the classpath (`ShippedFiles.bundledTextureIds`, over `ShippedFiles.BUNDLES`, which maps `VANILLA_TWEAKS` to `/retro/vanilla_tweaks` and holds nothing else).

- **`everyBundleHoldsOnlyTexturesThisGameHas`**: For `VANILLA_TWEAKS`, the bundle is not empty and each id is in the client jar.
  - For each `source` in `BUNDLES.keySet()`: `bundledTextureIds(source)` is not empty.
  - For each `id` of it: `textureInClientJar(id)` is true.
- **`everyBundledTextureIsCopiedFromItsBundle`**: Each id of each bundle decides `Copy(id, <its source>)` over `CLIENT_JAR`: no rule keeps or tints it away, and no other source stands in front of it.
  - For each `source` in `BUNDLES.keySet()` and each `id` in `bundledTextureIds(source)`: `realTextureRules().decide(id, CLIENT_JAR)` equals `Copy(id, source)`.

### `ShippedEquipmentTest`

Test: [`ShippedEquipmentTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedEquipmentTest.java) · Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java)

The shipped equipment rows: that every Wynncraft equipment asset (`WYNNCRAFT_EQUIPMENT`, taken from the pack) has a row, and that the vanilla armour the rows name exists.

- **`everyArmourMaterialWithAVanillaPieceShowsOneThatExists`**: Every material a row covers, plain and `pale_`, in every piece: gold shows `golden`, titanium (Wynncraft's tier above diamond) `netherite`, and chainmail, iron, diamond, netherite and leather their own.
  - For each material, `pale_` or not, and piece (`helmet`, `chestplate`, `leggings`, `boots`), with `model` = `minecraft:item/wynn/armor/<piece>/<pale><material>_<piece>`: `itemStub(model)` is present, and `stub.art()` equals `minecraft:item/<vanilla material>_<piece>`.
  - For a tint-proof stub: `parent()` equals `ParentKind.GENERATED`.
  - `textureInClientJar` of that texture is true.
- **`leatherIsTheVanillaLeatherPieceInTheStacksOwnDye`**: Wynncraft's leather and `pale_leather` models take the stack's dye on tint index 0, as vanilla's leather items do, so the stub is the vanilla model itself: its layer 0, the piece, takes the dye, and layer 1, the overlay, does not; both are in the items atlas. For each of `""` and `pale_`, and each piece, with `vanilla` = `minecraft:item/leather_<piece>`:
  - `itemStub("minecraft:item/wynn/armor/<piece>/<pale>leather_<piece>")` equals `Optional.of(Model(vanilla))`.
  - The client jar's model for `vanilla` has the parent `minecraft:item/generated`.
  - Its `layer0` equals `vanilla`.
  - Its `layer1` equals `vanilla + "_overlay"`.
  - Its `textures` has exactly those 2 entries.
  - For each of the two textures: `textureInClientJar` is true.
  - `Atlas.of` equals `Optional.of(Atlas.ITEMS)`.
- **`everyWynncraftEquipmentAssetHasARowAndItsVanillaAsset`**: Each of the 24 assets of pack `a43ae4e6` is decided by a row of its own, `keep` included, so a new one of Wynncraft's shows up as a test to extend rather than a silent keep.
  - For each entry of `WYNNCRAFT_EQUIPMENT`, with `id` = `minecraft:<asset>`: some `equipment` row's pattern matches `id`.
  - `equipmentAsset(id)` equals `Optional.empty()` for `keep`, and `Optional.of(<target>)` otherwise.
- **`everyEquipmentRowCoversAPinnedAsset`**: No `equipment` row is a typo or a stale name.
  - For each row of the real file, its pattern matches `minecraft:<asset>` for at least one key of `WYNNCRAFT_EQUIPMENT`.
- **`everyEquipmentTargetIsAVanillaAssetWhoseTexturesSameNameCopies`**: The generator copies vanilla's file as it is, so each layer's texture must be one the client jar has, and one `same_name` gives its 2013 art; vanilla stands for every source here.
  - The vanilla assets the rows pick for `WYNNCRAFT_EQUIPMENT` equal `{minecraft:leather, minecraft:chainmail, minecraft:iron, minecraft:gold, minecraft:diamond, minecraft:netherite}`.
  - For each: the `layers` of `ShippedFiles.json(target, "equipment")` is not empty (that helper asserts the resource is not null).
  - For each layer and each of its entries, with `id` = `<namespace>:entity/equipment/<layer>/<texture>`: `textureInClientJar(id)` is true.
  - `decide(id, CLIENT_JAR)` equals `Copy(id, VANILLA)`.

### `ShippedItemModelsTest`

Test: [`ShippedItemModelsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedItemModelsTest.java) · Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java), [`ItemTables`](../src/client/java/org/wynnvets/retro/manifest/ItemTables.java), the `ingredients` rows of [`retro.yml`](../src/client/resources/retro.yml)

The shipped item model rows and tables against the client jar and vetsmod's own assets: that the rows cover the pinned models and send them to the art each row names, that every stub is held like the item it shows and its parent ships with a blank, and the ingredients. `PINNED_MODELS` maps Wynncraft item models, taken from the pack, to what their stub shows: the texture a tint-proof stub draws, or the item model a model stub parents, as a path under `minecraft:` or in full for one of vetsmod's own. It covers weapons, armour and tools, keys, scrolls and papers, meals, saddles, gear boxes, the pouches, powders, runes, wards, the tier layer, the content book, the ability shard, the augments, Hashr's Crown, the compass menu's buttons, the tomes, the green plants (the undergrowth fragment among them), and of each table's family one name of each kind. Each powder is the dye Wynncraft's own `items/<colour>_dye.json` sends to it (pack `a43ae4e6`), as potion stacks draw the same models; both sizes of an element have a dye of their own. `realTables`, `realSections`, `tableModel`, `original`, `assertHeldLikeItsItem` and `generatedAccessoryModels` (the models `accessory_tiers` writes, empty slots included) are the helpers.

- **`redstoneTorchesAreVanillasCandlesAndEveryParentExists`**:
  - `blockModels()` equals the four rows: the two torches to `block/candle_one_candle_lit` and `block/candle_one_candle`, and the two wall torches to `vetsmod:block/retro/wall_candle_lit` and `wall_candle`.
  - Each parent is on the classpath.
- **`eachWoodsPaperIsInItsPlanksColourAndItsPlankIsItsDoor`**:
  - `paper_oak` copies `item/paper` in `0x9C7F4E`, oak planks' mean, and `paper_willow` in `0x4B5C39`, the tinted planks' mean.
  - The papers of oak, dark, sky, dernic, willow and maple each show their own copy.
  - `item/poplar_door` is in the client jar (it is new since 1.21.11) and `plank_willow` copies nothing, while `plank_pine` copies `item/spruce_door`.
- **`everyItemModelRowOutsideTheTablesCoversAPinnedModel`**: Every `item_models` row the tables did not make matches at least one model in `PINNED_MODELS`, so no hand-written row goes unchecked.
  - For each row whose pattern is not a table row's, some pinned model under `minecraft:item/wynn/` matches the pattern.
- **`everyTableFamilyHasAPinOfEachKind`**: Each `materials` family pins a name drawn from vanilla's art and one in a recipe's colour, and the content book pins an activity in every state.
  - For each family with a `vanilla` heading, a pinned model under its prefix draws a non-`vetsmod:` texture.
  - For each family with a recipe heading, a pinned model under its prefix draws a `vetsmod:` copy.
  - `gui/content_book/raid_active`, `raid_tracked` and `raid_locked` are pinned.
- **`everyTableRowMatchesOneModelAndNoOtherRowDoes`**: A table row is one literal model id, and exactly one `item_models` row, its own, matches it.
  - For each row the tables make, the count of `item_models` rows matching its model equals 1.
- **`everyTableRowDrawsArtThatExistsHeldAsItsItemIs`**: Each table row is a flat tint-proof stub of art that exists, held as the vanilla item whose icon it is.
  - Its stub is a `TintProof` of parent `GENERATED`.
  - The texture it draws, or its original if it is a copy, is in the client jar.
  - `assertHeldLikeItsItem` holds: the vanilla item named by the art draws that art on its `layer0` and parents what the stub parents.
- **`theMaterialTablesExpandToACopyAndARowPerName`**: A coloured name is a copy at `material/<family>_<name>` with a row on it; a vanilla name is a row on its texture and no copy.
  - The oil `bass` copy's source is `minecraft:item/water_bucket`, its `from` is `0x345FDA` and its colour `0x7E9A50`, and it is a hue copy.
  - `itemStub("minecraft:item/wynn/economy/fishing/oil_bass")` draws that copy.
  - `vetsmod:item/retro/material/oil_koi` has no copy.
- **`theContentBookTableMakesEachActivitysThreeRowsAndTwoCopies`**: Each activity has an active row on its art and tracked and locked rows on copies of it.
  - The table makes a row under `content_book/` per activity in `activities`, active and in each of `states`, the count worked out from the table.
  - `book/raid_tracked` copies `minecraft:item/red_dye` with `from` `0x808080` and colour `0xFFFFFF`.
  - `book/raid_locked` copies it with no `from` and colour `0x707070`.
- **`everyItemModelRowNamesAnAtlasTextureOrAnItemModel`**: The folder comes before any `$n`, so a row's template already shows its stub's atlas, or that its model is a vanilla item's or block's or one of vetsmod's retro models.
  - For each row of the real file with a model: the model starts with `minecraft:item/`, `minecraft:block/` or `vetsmod:item/retro/`.
  - For each other row: `Atlas.of(row.texture())` is present (`block/` or `item/`).
- **`pinnedModelsGetTheirVanillaItemFromTheClientJar`**: The pins cover the weapons and a skin of each, the armour, the tools, and the keys, paper, meals, saddles, gear boxes, pouches, powders and the rest of the families `PINNED_MODELS` lists.
  - For each entry of `PINNED_MODELS`: `itemStub("minecraft:item/wynn/<path>")` is present and its `art()` equals the pinned art: titanium shows netherite, the relik the iron pickaxe, leather the vanilla leather piece's model, the keys the tripwire hook's copy, the gear boxes vetsmod's chest, the grey plants their green copies, the arable chunk vetsmod's grass block, the tier layer vetsmod's tag and the ability shard vetsmod's lingering potion.
  - For a `ModelStub.TintProof`: `Atlas.of(art)` equals `Optional.of(atlas())`, so the stub's parent and blank come from the art's atlas (the hook's copy's is the blocks atlas), and `textureInClientJar(original(art))` is true: the art, or the original a copy holds.
  - For any other stub: `onClasspath(model, "models", ".json")` is true (vetsmod's own assets are on the classpath too) or the model is one `accessory_tiers` generates.
- **`everyStubIsHeldLikeTheVanillaItemItShows`**: A tint-proof stub is held as `minecraft:item/<kind>`, which must be the vanilla model that positions the item whose icon its art is: `minecraft:item/<name>`, the art's last path segment without a trailing `_top` (the large fern's icon is its top), for a block texture as for an item one (the poppy's icon is `block/poppy`). A model stub parents the vanilla item's own model, so it is held as the item is and is skipped.
  - For each pinned model, in sorted order, `assertHeldLikeItsItem` holds, with `art` = `original(stub.art())` (a copy draws its original's art: the keys' hook is `minecraft:block/tripwire_hook`) and `item` = `minecraft:item/<art's last segment>`: `inFull` of the `layer0` of the client jar's model for `item` equals `art`, so `item` is the item whose icon the stub shows.
  - `"minecraft:item/" + parent().yamlName()` equals `item` when its model has a `display` that is not just `head` (the bow: `minecraft:item/bow`), and otherwise `inFull` of its `parent` (`minecraft:item/handheld`, `minecraft:item/handheld_rod` for the fishing rod, or `minecraft:item/generated`).
- **`everyStubParentShipsWithABlankFromItsArtsAtlas`**: Each of the eight tint-proof parents a stub can name ships in vetsmod's assets, holds the art on an untinted layer, and takes its tint layer's blank from the art's atlas, so no stub draws from two atlases.
  - For each `ParentKind` (`HANDHELD`, `HANDHELD_ROD`, `BOW`, `GENERATED`) and `Atlas` (`BLOCKS`, `ITEMS`), with `stub` an `ModelStub.TintProof` drawing `minecraft:<folder>/stone` of that kind and atlas, `parent` the JSON of `model(stub.parentModel())` and `textures` its `textures` object (the model resource is not null, in `model`):
  - `parent`'s `parent` equals `minecraft:item/<kind>` (`handheld`, `handheld_rod`, `bow` or `generated`).
  - `textures`' `layer0` equals `stub.blank()`.
  - `textures`' `layer1` equals `#art`.
  - `textures`' `particle` equals `#art`.
  - `Atlas.of(stub.blank())` equals `Optional.of(atlas)`.
- **`theBlanksAreFullyTransparent`**: Both blanks are 16 by 16 and every pixel has alpha 0.
  - For each `Atlas`: the width of `texture("vetsmod:<folder>/retro/blank")` equals 16 (that helper asserts the resource is not null).
  - Its height equals 16.
  - For each of the 256 pixels: `getRGB(x, y) >>> 24` equals 0.
- **`modelsNoRowCoversKeepWynncraftsModel`**: Materials with no 2013 armour, Wynncraft's own armour, cosmetics, potions (which the `potions` rows cover instead), accessories, ingredients, the models Wynntils reads itself, and the neighbours of the families the rows cover (a key ingredient, dungeon fragments and tokens, props, the GUI's scroll, food and lootrun icons, the loot cache, the pouch screen's buttons, the emerald pouch, the blank rune, the tier layer's fade, and the frying pan) get no item stub.
  - `covered` equals `List.of()`, where `covered` collects each of `armor/boots/copper_boots`, `armor/chestplate/pale_copper_chestplate`, `armor/helmet/quartz_helmet`, `armor/leggings/hidden_leggings`, `armor/chestplate/tan_chestplate`, `armor/helmet/shaman_helmet`, `potion/mana_full`, `skin/hat/adventurer_hat`, `accessory/ring/ring_base_a`, `ingredient/gold_nugget`, `ingredient/skeleton_key`, `dungeon/fragment/decrepit_sewers`, `dungeon/token/ice_barrows`, `prop/quest_scroll`, `skin/dagger/frying_pan`, `outer_void/drop/frying_pan`, `gui/item_upgrader/scrolls`, `gui/trade_market/filter/scroll`, `gui/trade_market/filter/food`, `gui/lootrun/boon/loot`, `loot/cache`, `pouch/ingredient_add`, `pouch/ingredient_default`, `pouch/emerald_full`, `rune/blank`, `gui/layer/tier/fade`, `minecraft:item/oak_boat` and `minecraft:w1000` for which `itemStub(model)` is present.
- **`everyIngredientModelShipsOrIsGenerated`**: Each ingredient row's model exists: a vanilla one in the client jar, a vetsmod one as an accessory the pack writes, which the file spells out in full since it has only ids to name a parent with.
  - For each ingredient row whose value is not `keep` and starts with `vetsmod:`: `generatedAccessoryModels()` contains the value.
  - For each other such row: `onClasspath(value, "models", ".json")` is true.
  - At least one row is a `vetsmod:` one: the file has rows on generated accessories.
- **`ingredientsWithNoVanillaParentGetTheirLegacyIconOrKeepWynncrafts`**: Stems whose Wynncraft model (pack `a43ae4e6`) parents no vanilla model get the vanilla item of their legacy icon, or keep Wynncraft's model when that icon only selected Wynncraft's own art.
  - `ingredientParent("aspect_of_the_void")` equals `Optional.of("minecraft:item/enderman_spawn_egg")`: legacy `383:58`, and Wynncraft's model parents the missing `item/spawn_egg`.
  - `ingredientParent("penguin_egg")` equals `Optional.of("minecraft:item/egg")`: legacy `383:0`, a spawn egg naming no mob.
  - `ingredientParent("rocky_spirit")` equals `Optional.of("minecraft:item/light_blue_dye")`: legacy `351:12`, and Wynncraft's model parents its own powder art.
  - `ingredientParent("gilded_regalia")` equals `Optional.of("minecraft:item/golden_chestplate")`.
  - `ingredientParent("cursed_wings")` equals `Optional.of("minecraft:item/elytra")`.
  - `burial_talisman` gives `vetsmod:item/retro/accessory/necklace_netherite`.
  - `liff_leaf`, with no row of its own, has its `item_models` stub from `modelStub`.
  - For each of `butterfly_buckler` and `router_shield`: `ingredientParent` equals `Optional.empty()`.
- **`everyPlantIngredientFallsThroughToItsGreenCopy`**: The plant ingredients in `greenCopies` have no `ingredients` row, so `item_models` draws each on its green copy.
  - For each stem, `modelStub` is a `TintProof` of `vetsmod:block/retro/green/<copy>`, parent `GENERATED`, atlas `BLOCKS`.
  - `ingredients()` has no key for the stem.
- **`theGearBoxChestIsVanillasChestModelDrawnFromOneAtlas`**: `vetsmod:item/retro/chest` is vanilla's `ChestModel` (`createSingleBodyLayer`) as block-model elements in a template both chests share (`template_retro_chest`), held as vanilla's chest item is, every face on the chest's copy in the blocks atlas.
  - Its `parent`, and the ender chest's, equal `vetsmod:item/retro/template_retro_chest`; the template's `parent` equals `minecraft:item/template_chest` and it has no `textures`.
  - The client jar's `minecraft:item/template_chest` has a `display`.
  - The chest's `textures` are exactly `chest` and `particle`, each `vetsmod:block/retro/chest`, and `original("vetsmod:block/retro/chest")` equals `minecraft:entity/chest/normal`.
  - The template's elements' `from` and `to` equal `[1,0,1] [15,10,15]` (the bottom), `[1,9,1] [15,14,15]` (the lid at its offset) and `[7,7,15] [9,11,16]` (the latch), in that order.
  - `texture("minecraft:entity/chest/normal")` is 64 wide and 64 high.
  - For each element: its faces are exactly `north`, `east`, `south`, `west`, `up` and `down`.
  - For each face: its `texture` equals `#chest`; it has no `tintindex`; its `uv`, in the texture's pixels (4 per unit), is as wide as the face (the element's x size for `north`, `south`, `up` and `down`, its z size for `east` and `west`) and as high (its y size for a side, its z size for `up` and `down`); and every pixel of the jar's chest texture inside it has alpha `0xFF`, so no face samples the empty parts of the chest's layout.
- **`theGearBoxesAreTheChestInTheGuiAndInTheHand`**: Wynncraft draws a gear box from `gui/loot/<tier>` in the GUI and `loot/<tier>` elsewhere (`potion.json` selects on the display context); set boxes draw `loot/set` throughout.
  - For each tier of `unique`, `rare`, `legendary`, `fabled`, `mythic` and `set`, and each folder of `gui/loot/` and `loot/`: `itemStub("minecraft:item/wynn/<folder><tier>")` equals `Optional.of(ItemParent("vetsmod:item/retro/chest"))`.

### `ShippedManifestTest`

Test: [`ShippedManifestTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedManifestTest.java) · Subject: [`retro.yml`](../src/client/resources/retro.yml)

The shipped rule file as a file: it loads, holds exactly the known sections, and the client jar's assets are on the test classpath. `ShippedFiles` holds what the `Shipped*Test` suites share: the files are read as production reads them (`src/client/resources` is on the test runtime classpath), and so is the client jar (Loom's `minecraft-clientOnly`, which carries the vanilla assets), so the suites check that every vanilla texture, model and equipment asset the files name exists in the game. vetsmod's own assets are on the classpath too. `BUNDLES` maps the one bundled source, `VANILLA_TWEAKS`, to its folder, and `downloaded(source)` is true for an old client and for `VETSMOD`: `CLIENT_JAR` gives those no textures (a game that has not downloaded them, or is offline), and `EVERYTHING_BLANK` gives every source but the downloaded ones every texture. `wynncraftShipsAll(has)` builds the pack facts in which Wynncraft ships every texture asked about, none of them blank, and `has` says who else has what (`CLIENT_JAR` is one). `textureIds(root)` lists the textures of a pack folder as the generator does, through `PackFiles.folder` and `PackFiles.textureIds`, and `clientJarTextureIds` and `bundledTextureIds` are it over the client jar and a bundle. The Wynncraft pack is not, so the suites pin ids taken from Wynncraft pack `a43ae4e6` and check that the rows cover them and send them where each row says. A new shipped family or section goes in a `Shipped<Family>Test`, and a parser test in `<Family>SectionsTest`.

- **`theRealFilesLoadWithoutError`**: `RetroManifest.load()` reads both shipped files with nothing catching, so a malformed edit, a repeated section included, fails the build rather than emptying the retro pack in game.
  - `manifest.sameName().size()` is above 0.
  - `manifest.itemModels().size()` is above 0.
  - `manifest.models().ingredients().size()` is above 0.
- **`theRealFilesHaveExactlyTheKnownSections`**: Each shipped file's top-level keys, read with a plain SnakeYAML load, are exactly the sections the parser knows, so a misspelt section fails the build instead of silently losing its rows.
  - `sectionNames("/retro.yml")` equals `RetroManifest.SECTIONS`.
  - In the helper `sectionNames`, the resource stream is not null.
- **`theClientJarsAssetsAreOnTheTestClasspath`**: The guard for the existence checks below, which would otherwise fail for the wrong reason.
  - `textureInClientJar("minecraft:block/stone")` is true.
  - `onClasspath("minecraft:item/stick", "models", ".json")` is true.

### `ShippedOldClientsTest`

Test: [`ShippedOldClientsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedOldClientsTest.java) · Subject: the `old_clients` and `old_client_clears` rows of [`retro.yml`](../src/client/resources/retro.yml)read by [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java)

The shipped old-client rows against the files each old client has. The old jars are not on the classpath, but their texture names are: [`src/test/resources/retro/old_clients/`](../src/test/resources/retro/old_clients) holds one `<version>.txt` per client (`1.7.10.txt` and so on), listed from Mojang's jars, names only and no art. The suite works out once, for each client, the targets its rows take (`TAKEN`): `OldClientRules.targets` over the texture ids the client jar has today (`ShippedFiles.clientJarTextureIds`), kept when the row's file is in the client's list, or is blank. `HELD` is the texture ids of those targets, and the row test reads their row indices. It then tries the real `sources` rows under two sets of pack facts: `ONLINE`, where every old client holds what its rows take (and the other sources answer as `CLIENT_JAR` does), and `CLIENT_JAR`, where the old clients hold nothing, as in a game that has not fetched them or is offline. The class Javadoc has the recipe for listing a new client: its jar is the uri in `OldClients.JARS`, and each of its `assets/minecraft/textures` `.png` entries is a line, `minecraft:<path under textures, without .png>`.

- **`everyRowTakesAFileItsClientHasForATextureThereIsToday`**: No row is a typo, a stale name or a file no client has.
  - For each client with rows, the rows that no texture takes (the first matching row, with a file the client has or a blank) are collected as `<version>: <pattern>`, and that list equals `List.of()`.
- **`noRowTakesATextureWynncraftsOwnAlwaysKeeps`**: For each client, each texture it holds matches none of the `keep_wynncraft` patterns: an old client never offers art the rules keep as Wynncraft's.
- **`every2013VillagerLayerComesFrom1710AndTheHoodAndHemAreCleared`**: Over every client jar texture that matches `minecraft:entity/villager/(villager|type/\w+|profession/\w+|profession_level/\w+)`.
  - There are more than 20 such layers.
  - For each layer, 1.7.10 holds it.
  - For a `type/` or `profession_level/` layer, the target file is null: 1.7 had no biome or level layers, so they are blank.
  - For any other layer, the target file is one of `farmer`, `librarian`, `priest`, `smith`, `butcher` and `villager` under `minecraft:entity/villager/`.
  - For any other layer, `OldClientRules.clears(sections.oldClientClears(), layer)` has 2 rectangles: the hood and the hem.
- **`aVillagerIs1710sWholeOnlineAndTodaysWholeOffline`**: `decideAll` over every `minecraft:entity/` texture of the client jar, as a generation decides them, so the zombie villagers, which no old client has, are decided beside the villagers.
  - Under `ONLINE` each villager layer decides `Copy(layer, MINECRAFT_1_7_10)`, and each `minecraft:entity/zombie_villager/` texture (there is at least one) `Copy(layer, VANILLA)`: the two models are separate layer groups, so the zombie villagers' source does not undo the villagers'.
  - Under `CLIENT_JAR` each villager layer decides `Copy(layer, VANILLA)`.
- **`theOldestClientWithTheArtWinsOverTheBundledArt`**: `decide` under `ONLINE`, where the bundled Vanilla Tweaks art is also present.
  - `inVanillaTweaks("minecraft:block/white_wool")` is true: the offline fallback.
  - `minecraft:block/white_wool` decides `Copy(id, MINECRAFT_1_7_10)`.
  - `minecraft:block/acacia_door_top` decides `Copy(id, MINECRAFT_1_8_9)`.
  - `minecraft:entity/shield/base` decides `Copy(id, MINECRAFT_1_9_4)`.
  - `minecraft:item/oak_boat` decides `Copy(id, MINECRAFT_1_7_10)`: 1.7.10's boat icon.
  - `minecraft:entity/boat/oak` decides `Copy(id, VANILLA_TWEAKS)`: the boats stay oarless, as 1.7's boat has another layout and 1.9's has oars.
### `ShippedPanoramaTest`

Test: [`ShippedPanoramaTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedPanoramaTest.java) · Subject: the main menu's panorama rows of [`retro.yml`](../src/client/resources/retro.yml), against [`HostedPanorama`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java)

Retro's main menu shows Old Detlas, which is downloaded and not bundled, so the jar holds no faces to walk. The suite pins what the rules and the download must agree on: the rules read the panorama from `VETSMOD` alone, and the download keeps each face where the rules look. `PANORAMA` lists the six ids, `minecraft:gui/title/background/panorama_0` to `_5`. `facts(downloaded)` is a `ShippedFiles.wynncraftShipsAll` (Wynncraft ships every texture, none is transparent) in which every source has it but `VETSMOD`, which has it only when `downloaded` is true.

- **`theMainMenusPanoramaIsReadFromVetsmodsDownloadAlone`**: Each face has the downloaded art as its only source, so until it is downloaded Wynncraft's stays.
  - For each id of `PANORAMA`: `sourceOrder(id)` of the real rules equals `[VETSMOD]`.
  - `decide(id, facts(true))` equals `Copy(id, VETSMOD)`.
  - `decide(id, facts(false))` equals `Keep(NO_RULE)`: until it is downloaded Wynncraft's stays, not vanilla's.
- **`theDownloadKeepsEachFaceWhereTheRulesLookForIt`**: `RetroPackInjector` opens Old Detlas's folder as the `vetsmod` source's pack, so each face sits at its id's place in a pack.
  - For each face 0 to 5: `HostedPanorama.OLD_DETLAS.path(face)` equals `assets/minecraft/textures/` plus the id of `PANORAMA` without `minecraft:`, plus `.png`.

### `ShippedPartsTest`

Test: [`ShippedPartsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedPartsTest.java) · Subject: [`PartSections`](../src/client/java/org/wynnvets/retro/manifest/PartSections.java), [`PartFilter`](../src/client/java/org/wynnvets/retro/rules/PartFilter.java)

The shipped `parts` rows: that every part has a row, and that the ids the rule file acts on land in the part they should. `MODELS` and `TEXTURES` are the samples, `FAMILIES` the part of each folder of Wynncraft's models, and `modelOwner` and `textureOwner` ask `PartFilter` which part's going off turns an id off.

- **`rows`**: Helper: the real file's `parts`.
- **`withOff`**: Helper: a filter with one part off.
- **`modelOwner`**: Helper: the part whose going off turns a model off, or null.
- **`textureOwner`**: Helper: the part whose going off turns a texture off, with no shared art, or null.
- **`family`**: Helper: the part a model belongs to by its folders, `ITEMS` for a folder `FAMILIES` does not name.
- **`everyPartHasARowInTheOrderTheEnumDeclaresThem`**: The keys of `parts()` equal `RetroPart.values()`, in order.
- **`everyPinnedModelLandsInItsFamilysPart`**: For each of `ShippedItemModelsTest`'s `PINNED_MODELS`: `modelOwner` equals `family` of it.
- **`everyTableRowsModelLandsInItsTablesPart`**: Over what the real tables make.
  - For each `item_models` row: `modelOwner` of its one id equals `SCREENS` under `gui/content_book/` and `CRAFTING` otherwise (`materials`).
  - For each `potions` row: `modelOwner` of its full bottle, or its Avomod model, equals `POTIONS`.
- **`wynncraftsModelsLandInTheirParts`**:
  - For each of `MODELS`: `modelOwner` of `minecraft:item/wynn/<path>` equals its part: weapons and skins `WEAPONS`, armour `ARMOUR`, tools `TOOLS`, ingredients and the `economy/` models `CRAFTING`, potions `POTIONS`, loot and mastery tomes `GEAR_BOXES`, the tier layer `HIGHLIGHTS`, the rest of `gui/`, every empty slot's placeholder among it, `SCREENS`, and keys, scrolls, powders, runes, wards and both of the content book's models `ITEMS`.
  - `modelOwner` of `avomod2:item/potion_health` equals `POTIONS`.
- **`theBlockModelsAreTheBlocksPart`**: For each `block_models` key: `modelOwner` equals `BLOCKS`.
- **`theTextureSamplesLandInTheirParts`**: For each of `TEXTURES`: `textureOwner` equals its part: `block/` (signs and beds among them) and the block entities' `entity/` textures (banners, chests, the conduit, decorated pots, the bell, shulker boxes, the enchanting table's book, the beacon's and end gateway's beams, the end portal) `BLOCKS`, the rest of `entity/`, the shield's art among it, `MOBS` but `entity/equipment/`, `ARMOUR`, whose `llama_body` is `MOBS`; `item/` `ITEMS`, `mob_effect/` `EFFECTS`, the containers, widgets, slot sprites, `wynn/gui/slot/` and the main menu's panorama `SCREENS`, the tooltips `TOOLTIPS`, and the HUD's sprites `HUD`.
- **`everyPinnedTintAndVariantIsTheBlocksPart`**:
  - For each of `PINNED_TINTS`: `textureOwner` equals `BLOCKS`.
  - For each of `PINNED_VARIANTS`: `textureOwner` of `minecraft:block/variants/<variant>` equals `BLOCKS`.
- **`theTexturesTheStepsDrawLandInTheirParts`**:
  - For each of `blank_textures`: `textureOwner` equals `HUD`.
  - For each of `wynntils_textures`: `SCREENS`.
  - For each of `image_edits`: `SCREENS`.
- **`everyWynntilsSettingBelongsToAPart`**:
  - The features of `wynntils_config` equal `ItemHighlight`, `CustomPlayerListOverlay`, `UnidentifiedItemIcon`, `MountJumpBar` and `WynntilsContentBook`.
  - For each feature and each part: `settingOn` is false with that part off only for `HIGHLIGHTS`, `PLAYER_LIST`, `GEAR_BOXES`, `HUD` and `SCREENS` respectively.
- **`theShieldsRowIsCraftingsAndTheOtherStackRowsItems`**: For each `stack_models` row: `part()` equals `CRAFTING` for `minecraft:shield`, and `ITEMS` otherwise.

### `ShippedPotionsTest`

Test: [`ShippedPotionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedPotionsTest.java) · Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java)

The shipped potion rows: that every potion model gets its family's liquid (`POTION_FAMILIES`, `AVOMOD_POTIONS`), and that the potion parent draws it under the vanilla bottle.

- **`everyPotionModelGetsItsFamilysLiquidWhateverItsFill`**: Each of Wynncraft's 27 potion models, and the seven Avomod models. Wynncraft's empty, half and full potions are all full of liquid in its own art (pack `a43ae4e6`), and "empty" is not an empty bottle: a Potion of Dexterity [1/2], custom model data 3441, draws `dexterity_empty`.
  - For each family and fill of `empty`, `half` and `full`: `potionStub("minecraft:item/wynn/potion/<family>_<fill>").orElseThrow().liquid()` equals `RetroAssetIds.potionLiquid(<family>)`, a copy of `minecraft:item/potion_overlay` in the family's colour.
  - For each entry of `AVOMOD_POTIONS`: `potionStub("avomod2:item/<model>").orElseThrow().liquid()` equals its family's liquid.
  - `potionStub("avomod2:item/potion_rainbow")` equals `Optional.empty()`: Avomod's crafted and mixed potions keep Avomod's art.
- **`everyPotionRowCoversAPinnedModel`**: No `potions` row is a typo or a stale path.
  - For each row of the real file, its pattern matches at least one of the 27 Wynncraft potion models (`minecraft:item/wynn/potion/<family>_<empty|half|full>`) and the seven `avomod2:item/<model>` ids.
- **`thePotionParentDrawsTheTintedLiquidUnderTheVanillaBottleFromOneAtlas`**: `model(RetroAssetIds.TINTED_POTION)` and its `textures`; a stub drawing from two atlases would send Wynncraft's whole `potion.json` to the missing model, and layer 0 takes the stack's colour, so it is a blank.
  - Its `parent` equals `"minecraft:item/generated"`.
  - `layer0` equals `"vetsmod:item/retro/blank"`.
  - `layer1` equals `"#liquid"`.
  - `layer2` equals `RetroAssetIds.POTION_BOTTLE`.
  - `particle` equals `"#liquid"`.
  - For each of the blank, `potionLiquid("mana")`, `RetroAssetIds.POTION_BOTTLE` and `POTION_OVERLAY`: `Atlas.of` equals `Optional.of(Atlas.ITEMS)`.
  - `textureInClientJar(POTION_OVERLAY)` is true.
  - `textureInClientJar(RetroAssetIds.POTION_BOTTLE)` is true.
- **`thePotionRecipeTintsEveryVisiblePixelOfTheLiquid`**: The recipe's outline rule keeps a near-black line, and the liquid has none to keep.
  - The `potion_overlay` recipe's art equals `POTION_OVERLAY`.
  - For each visible pixel of the jar's overlay: `recipe.recolour(0x385DC6)` equals `Recolours.tint(0x385DC6)`.

### `ShippedScreensTest`

Test: [`ShippedScreensTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedScreensTest.java) · Subject: [`ScreenSections`](../src/client/java/org/wynnvets/retro/manifest/ScreenSections.java)

The shipped screen rows: the titles, the slot fills' first and last rows and their labels, the hidden effects and the Wynntils settings. What the rows between pick on each screen, and in which glass, is `RetroSlotsTest`'s.

- **`realTitle`**: Helper: the title the real `container_titles` rows give a Wynntils container class (the first row whose pattern matches the whole name), or empty.
- **`theBanksAndTheTradeMarketGetPlainTitles`**: The Wynntils classes in `models/containers/containers/` (`personal/`, `trademarket/`) get their seeded titles; the Members screen and a class that only starts like a row get none.
  - For each of `AccountBankContainer` (`Account Bank`), `CharacterBankContainer` (`Character Bank`), `TradeMarketContainer` (`Trade Market`), `TradeMarketBuyContainer` (`Trade Market: Buy`), `TradeMarketSellContainer` (`Trade Market: Sell`), `TradeMarketOrderContainer` (`Trade Market: Order`), `TradeMarketFiltersContainer` (`Trade Market: Filters`) and `TradeMarketTradesContainer` (`Trade Market: Trades`): `realTitle(class)` equals `Optional.of(title)`.
  - The rest of Wynntils' `PersonalStorageContainer` family gets its titles: `MiscBucketContainer` (`Misc. Bucket`), `BookshelfContainer` (`Bookshelf`), `PersonalBlockBankContainer` (`Block Bank`), `IslandBlockBankContainer` (`Island Block Bank`).
  - `realTitle("GuildMemberListContainer")` is empty: its title is text, which the readable title keeps.
  - `realTitle("TradeMarketRevealItemsContainer")` is empty: the patterns match whole names.
- **`characterInfoAndTheContentBookGetPlainTitlesAndTheAbilityTreeKeepsItsArt`**: Wynntils' class names, the same in 4.1.17 (built against) and 4.2.16 (run).
  - `realTitle("CharacterInfoContainer")` equals `Optional.of("Character Info")`.
  - `realTitle("ContentBookContainer")` equals `Optional.of("Content Book")`.
  - For each of `AbilityTreeContainer`, `AbilityTreeResetContainer` and `AspectsContainer`: `realTitle(class)` equals `Optional.of(RetroManifest.KEEP)`.
  - `realTitle("CharacterCreationContainer")` is empty: no row.
- **`theSlotFillsStartWithThePlayersSlotsAndEndWithEveryOtherScreensSlots`**: The player row first and the catch-all last; what the rows between pick, `RetroSlotsTest` pins.
  - `slotFills().get(0)` equals `PlayerSlots()`.
  - The last row's `titles()` pattern equals `.*`.
  - Its `all()` is true.
  - Its `fallback()` is true.
- **`everyContainerWithSlotFillsHasItsLabelDrawnByRetro`**: Slot fills apply only on a screen whose label retro draws, so a container row on a class whose title is `keep` would never paint. The content book is a Wynntils full-screen view, where only rows naming its class apply.
  - For each of `TradeMarketContainer`, `TradeMarketOrderContainer`, `TradeMarketFiltersContainer`, `ContentBookContainer`, `MasteryTomesContainer`, `TradeMarketRevealItemsContainer`, the two `Blacksmith` and two `ItemIdentifier` screens, `GuildBankContainer`, `GuildManagementContainer`, `MountFeederContainer`, `CharacterInfoContainer`, `CraftingStationContainer`, `TradeMarketBuyContainer`, `TradeMarketSellContainer`, `TradeMarketTradesContainer`, `AccountBankContainer`, `CharacterBankContainer`, `MiscBucketContainer`, `BookshelfContainer`, `PersonalBlockBankContainer` and `IslandBlockBankContainer`: some `ContainerSlots` row's `containers()` pattern matches it.
  - `realTitle(class)` is not `keep`.
- **`theAttackSpeedEffectsAreHidden`**: Wynncraft's attack speed is an endless haste or mining fatigue.
  - The patterns of `hiddenInventoryEffects()` equal `["minecraft:(haste|mining_fatigue)"]`.
- **`theWynntilsSettingsAreTheFiveSeeded`**: `/wynntils config set ItemHighlight highlightTexture tag` and `/wynntils config set CustomPlayerListOverlay userEnabled false`; `/wynntils config set UnidentifiedItemIcon userEnabled false`, whose icon would sit on retro's gear box icons (its texture setting has no "none"); `/wynntils config set MountJumpBar userEnabled false`, whose bar would sit on vanilla's; and `/wynntils config set WynntilsContentBook shiftBehaviorConfig enabledIfShiftHeld`: the feature's short name (`WynntilsContentBookFeature`), its `Config` field, and `ShiftBehavior.ENABLED_IF_SHIFT_HELD` as `EnumUtils.toJsonFormat` writes it, which `tryParseStringValue` reads back (`fromJsonFormat`), in 4.1.17 and 4.2.16 alike; and nothing else.
  - `wynntilsConfig()` equals `[WynntilsSetting(ItemHighlight, highlightTexture, tag), WynntilsSetting(CustomPlayerListOverlay, userEnabled, false), WynntilsSetting(UnidentifiedItemIcon, userEnabled, false), WynntilsSetting(MountJumpBar, userEnabled, false), WynntilsSetting(WynntilsContentBook, shiftBehaviorConfig, enabledIfShiftHeld)]`.

### `ShippedStacksTest`

Test: [`ShippedStacksTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedStacksTest.java) · Subject: [`StackSections`](../src/client/java/org/wynnvets/retro/manifest/StackSections.java)

The shipped stack rows: that every outlined icon has art, and every gear box type its icon.

- **`everyOutlinedIconHasArtThatExists`**: The real file's keys are the five weapon types and the six tome types but `GUILD_TOME`, which is the real shield in `gear_box_icons`, and each texture is in the client jar.
- **`everyGearTypeOfABoxShowsTheItemRetroShowsItsClassOrPieceAs`**: The gear types a box can be, as Wynntils' `UnidentifiedItemIconFeature` draws them (its icons also cover the tome and charm, which are not boxes).
  - The keys of `gearBoxIcons()` equal `{HELMET, CHESTPLATE, LEGGINGS, BOOTS, RING, NECKLACE, BRACELET, GUILD_TOME}`; the checks below are on each row's `item()`.
  - For each weapon type and a pinned model of its class (`weapon/warrior/spear_air_a`, `weapon/mage/wand_basic_wood`, `weapon/assassin/dagger_fire_c`, `weapon/archer/bow_thunder_b`, `weapon/shaman/relik_basic_wooden`): `outlinedIcons().get(type).art()` equals the `art()` of that model's `itemStub`, so a weapon's icon is the art its class's stubs show.
  - For each piece: its icon equals `minecraft:iron_<piece>`.
  - `RING`'s icon equals `minecraft:gold_nugget`.
  - `NECKLACE`'s equals `minecraft:lead`.
  - `BRACELET`'s equals `minecraft:clock`.
  - For each icon: `onClasspath(item, "items", ".json")` is true: the jar has the item definition the pack copies. The copy's id is `RetroAssetIdsTest`'s.

### `ShippedTexturesTest`

Test: [`ShippedTexturesTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedTexturesTest.java) · Subject: [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java), [`retro.yml`](../src/client/resources/retro.yml)

The shipped texture rows against the client jar: the sources, the aliases, the variants, the tints and the decisions the rows give the textures Wynncraft repaints. `PINNED_TINTS` and `PINNED_VARIANTS` pin the ids taken from the Wynncraft pack; `PINNED_TINTS` holds, beside the plants and blocks it tints, Wynncraft's dark variants (each its stone darkened as Wynncraft darkened it, against Wynncraft's own copy of that stone) and its molten rock (the 2013 magma).

- **`wynncraftsGreenPlantsTakeItsColourUnderTheBiomesTint`**: `decide` of the fern, large fern, short and tall grass, vine and a short grass variant is a `Tint` with an `Auto` factor.
- **`theRealSourcesReadTheOldestArtFirstAndTheGuiFromVanilla`**: The shipped `sources` rows: the old clients answer first, oldest first, then Vanilla Tweaks, Programmer Art and vanilla; the GUI and the villagers read an old client or vanilla.
  - `sourceOrder("minecraft:block/stone")`, `sourceOrder("minecraft:item/stick")` and `sourceOrder("minecraft:entity/chest/normal")` each equal `[MINECRAFT_1_7_10, MINECRAFT_1_8_9, MINECRAFT_1_9_4, VANILLA_TWEAKS, PROGRAMMER_ART, VANILLA]`.
  - `sourceOrder("minecraft:entity/villager/profession/farmer")` equals `[MINECRAFT_1_7_10, VANILLA]`: a villager is 1.7.10's whole or today's.
  - `sourceOrder("minecraft:gui/sprites/hud/heart/withered_full")` equals `[VANILLA_TWEAKS, VANILLA]`: the withered hearts are the GUI's one tweak, and no old client is asked.
  - `sourceOrder("minecraft:gui/container/inventory")` equals `[MINECRAFT_1_7_10, VANILLA]`: Programmer Art's GUI files would mix two looks.
  - `sourceOrder("minecraft:gui/sprites/widget/button_highlighted")` equals `[MINECRAFT_1_7_10, VANILLA]`.
- **`everyAliasRowCoversAPinnedTexture`**: No alias row is a typo or a stale name.
  - For each alias row of the real file, its pattern matches at least one of `minecraft:block/variants/<name>` for a name in `PINNED_VARIANTS`, `minecraft:block/<face>` for a face in `PISTON_FACES`, `minecraft:block/purpur_block`, `minecraft:block/purpur_pillar_top`, `minecraft:wynn/gui/slot/<piece>` for a piece in `ARMOUR_PIECES`, and `minecraft:gui/sprites/tooltip/<style>_background` or `_frame` for a style in `TOOLTIP_STYLES`.
- **`everyWynncraftTooltipStyleGetsVanillasNineSliceTooltip`**: Every style's frame and background, and vanilla's own (which Wynncraft repaints), become vanilla's, whose `.mcmeta` makes them nine-slice sprites.
  - For each `part` of `background` and `frame`, with `vanilla` = `minecraft:gui/sprites/tooltip/<part>`: `onClasspath(vanilla, "textures", ".png.mcmeta")` is true.
  - `decide(vanilla, CLIENT_JAR)` equals `Copy(vanilla, VANILLA)`: Wynncraft repaints it.
  - For each style in `TOOLTIP_STYLES`: `decide("minecraft:gui/sprites/tooltip/<style>_<part>", CLIENT_JAR)` equals `Copy(vanilla, VANILLA)`.
- **`theContainerTexturesWynncraftRepaintsBecomeVanillas`**:
  - For each of `generic_54`, `hopper`, `horse` and `inventory`: `decide("minecraft:gui/container/<name>", CLIENT_JAR)` equals `Copy` of the same id from `VANILLA`.
- **`emptyArmourSlotsShowVanillasGreySilhouettes`**: Wynncraft (pack `a43ae4e6`) fills an empty armour slot with a placeholder item whose model, `item/wynn/gui/slot/<piece>`, draws its orange `wynn/gui/slot/<piece>`, and blanks the slot's own silhouette; both become vanilla's grey one. The accessory placeholders have no vanilla silhouette, and the offhand's shield stays blank under the panel grey `image_edits` paints there.
  - For each piece in `ARMOUR_PIECES`, with `silhouette` = `minecraft:gui/sprites/container/slot/<piece>`: `decide("minecraft:wynn/gui/slot/<piece>", CLIENT_JAR)` equals `Copy(silhouette, VANILLA)`.
  - `decide(silhouette, EVERYTHING_BLANK)` equals `Copy(silhouette, VANILLA)`: `same_name` wins over Wynncraft's blank.
  - For each of `ring`, `bracelet` and `necklace`: `decide("minecraft:wynn/gui/slot/<accessory>", CLIENT_JAR)` equals `Keep(NO_RULE)`.
  - `decide("minecraft:gui/sprites/container/slot/shield", CLIENT_JAR)` equals `Keep(KEEP_WYNNCRAFT)`.
- **`theHudRetroDrawsBecomesVanillasOverWynncraftsBlanks`**: `RetroHud` draws vanilla's hearts, food, armour, air and experience bar and leaves vanilla's jump bar, all of which Wynncraft (pack `a43ae4e6`) ships fully transparent, over the vanilla hotbar, which it repaints under its ornate frame. A `same_name` copy beats the automatic keep of a blank, and the GUI reads vanilla, but for the withered hearts.
  - For each of `hud/heart/container`, `hud/heart/half`, `hud/heart/full`, `hud/heart/poisoned_half`, `hud/heart/poisoned_full`, `hud/heart/container_blinking`, `hud/heart/half_blinking`, `hud/heart/full_blinking`, `hud/heart/poisoned_half_blinking`, `hud/heart/poisoned_full_blinking`, `widget/button`, `widget/button_highlighted`, `hud/food_empty`, `hud/food_half`, `hud/food_full`, `hud/armor_empty`, `hud/armor_half`, `hud/armor_full`, `hud/air`, `hud/air_empty`, `hud/air_bursting`, `hud/experience_bar_background`, `hud/experience_bar_progress`, `hud/jump_bar_background`, `hud/jump_bar_cooldown`, `hud/jump_bar_progress`, `hud/hotbar`, `hud/hotbar_selection`, `hud/hotbar_offhand_left` and `hud/hotbar_offhand_right` under `minecraft:gui/sprites/`: `textureInClientJar(id)` is true.
  - `decide(id, EVERYTHING_BLANK)` equals `Copy(id, VANILLA)`.
  - `decide(id, CLIENT_JAR)` equals `Copy(id, VANILLA)`.
- **`wynncraftsOtherGuiSpritesStayItsOwn`**: No rule covers its other GUI sprites, its other HUD sprites among them, which retro draws nothing new with: a mount's hearts, the attack indicators, and the heart and food kinds `RetroHud` never draws.
  - For each of `hud/heart/vehicle_full`, `hud/hotbar_attack_indicator_progress`, `hud/crosshair_attack_indicator_full`, `hud/heart/frozen_full`, `hud/food_full_hunger`, `container/slot_highlight_back` and `boss_bar/white_background` under `minecraft:gui/sprites/`: `decide(id, CLIENT_JAR)` equals `Keep(NO_RULE)`.
- **`pinnedVariantsBecomeTheirVanillaBlockFromTheClientJar`**: Each pinned variant becomes its vanilla block's texture, and since only vanilla has anything under `CLIENT_JAR`, the target exists in the client jar. The pins include `stone_0` → `stone`, `dirt_top_0` → `dirt`, `grass_top_1` → `grass_block_top`, `pumpkin_bottom` → `pumpkin_top`, `oak_planks_flat` → `oak_planks`, `iron_bars_top` → `iron_bars`, and `piston_bottom`, `piston_inner`, `piston_side_sticky` and `piston_top_sticky` → `piston_top`.
  - For each entry of `PINNED_VARIANTS`: `decide("minecraft:block/variants/<name>", CLIENT_JAR)` equals `Copy("minecraft:block/<block>", VANILLA)`.
- **`variantsWithNoVanillaBlockKeepWynncraftsTexture`**: Wynncraft's own blocks match no tint or alias, and no source has them by name.
  - For each of `dead_grass_2`, `crops_wheat`, `chain`, `cauldron_side`, `enchanting_table_side`, `chiseled_red_sandstone_0`, `candle_flame`, `potted_cactus` and `books`: `decide("minecraft:block/variants/<name>", CLIENT_JAR)` equals `Keep(NO_RULE)`.
- **`theSixSidedPistonIsThePlankFaceOnEverySide`**: Wynncraft's pistons are crates (pack `a43ae4e6`): vanilla's `piston` blockstate, which it leaves alone, draws `block/piston`, `block/piston_base` and the heads with vanilla's piston textures, repainted; its own `sticky_piston` blockstate draws `variants/sticky_piston` (bottom, platform, side) and `variants/sticky_piston_base` (bottom, inside, side) with four textures of its own. Every one becomes the plank face, which `same_name` makes 2013's.
  - For each face in `PISTON_FACES`: `decide("minecraft:block/<face>", CLIENT_JAR)` equals `Copy("minecraft:block/piston_top", VANILLA)`.
  - For each of `piston_bottom`, `piston_inner`, `piston_side_sticky` and `piston_top_sticky`: `decide("minecraft:block/variants/<face>", CLIENT_JAR)` equals the same.
  - `decide("minecraft:block/piston_top", CLIENT_JAR)` equals the same: the plank face itself, by `same_name`.
- **`pinnedTexturesGetTheirTints`**: Each pinned texture is tinted as `PINNED_TINTS` says, its texture ids filled in; under `CLIENT_JAR` vanilla supplies every read.
  - For each entry of `PINNED_TINTS`: `decide("minecraft:<texture>", CLIENT_JAR)` equals its decision.
- **`everyTintRowCoversAPinnedTexture`**: No `tints` row is a typo or a stale name.
  - For each row of the real file, its pattern matches `minecraft:<texture>` for at least one key of `PINNED_TINTS`.
- **`everyTextureATintReadsIsAVanillaBlockTexture`**: A tint's source and its `match` texture come from the sources, for which vanilla stands here, and a `relative_to` texture is read from Wynncraft's pack or, where Wynncraft ships none, vanilla's. A like also reads what the row it names reads for the texture it names.
  - For each key of `PINNED_TINTS`: the real rules' `decide("minecraft:<texture>", CLIENT_JAR)` is a `TextureDecision.Tint`.
  - For that decision, and for the decision a like carries (`like()`), for its `from()` and its `match` or `relative_to` texture (a colour, `auto`, a like or no tint reads its source alone): `textureInClientJar` is true.
  - `Atlas.of` equals `Optional.of(Atlas.BLOCKS)`.
- **`aTintBeatsTheSameNameCopy`**: Under `EVERYTHING_BLANK` every source but the downloaded ones (the old clients and vetsmod's panorama: nothing) and the bundled art (what vetsmod bundles) has every texture, so `same_name` would copy it; the tint comes first, and a block reads Programmer Art first.
  - `decide("minecraft:block/note_block")` equals `Tint("minecraft:block/note_block", PROGRAMMER_ART, match(block/oak_log), 1, 1)`.
- **`skyWoodIsThePlainOakLogOnEveryFace`**: Under `EVERYTHING_BLANK`, `decide` of `purpur_block`, `purpur_pillar` and `purpur_pillar_side` equals `Copy("minecraft:block/oak_log", PROGRAMMER_ART)`, and of `purpur_pillar_top` equals `Copy("minecraft:block/oak_log_top", PROGRAMMER_ART)`.
- **`furnacesDispensersAndDroppersAreCalmedAndTheLitFurnaceStaysStill`**: The two plain faces (`furnace_side`, `furnace_top`) take the 2013 stone bricks' colour at contrast 0.45, and the dispenser's, dropper's and furnace's fronts exactly the change of the face beside them (`PINNED_TINTS`); like any block, a face, and the face a like names, reads Programmer Art first, ahead of `same_name`. Only Wynncraft's lit furnace is animated (16x32, frametime 28, in `a43ae4e6`); vanilla's, like Programmer Art's, is one still frame with no `.mcmeta`, so the tint writes a still texture and no `.mcmeta`, and Wynncraft's, in a pack below, is not read for it.
  - `decide("minecraft:block/furnace_front_on", EVERYTHING_BLANK)` equals `Tint("minecraft:block/furnace_front_on", PROGRAMMER_ART, Like("minecraft:block/furnace_side"), 1, 0.45, side)`, where `side` is `furnace_side`'s own decision.
  - `decide("minecraft:block/furnace_side", EVERYTHING_BLANK)` equals `side`, `Tint("minecraft:block/furnace_side", PROGRAMMER_ART, match(block/stone_bricks), 1, 0.45)`.
  - `decide("minecraft:block/dispenser_front", EVERYTHING_BLANK)` equals `Tint("minecraft:block/dispenser_front", PROGRAMMER_ART, Like("minecraft:block/furnace_side"), 1, 0.45, side)`.
  - `onClasspath("minecraft:block/furnace_front_on", "textures", ".png.mcmeta")` is false.
  - `texture("minecraft:block/furnace_front_on")`'s width equals its height: one square frame.
- **`eachDispenserAndDropperFrontIsLikeTheFaceItsModelDrawsBesideIt`**: Wynncraft overrides none of these blockstates or models. A front facing sideways (`orientable`) sits between `furnace_side` faces, one facing up or down (`orientable_vertical`) among `furnace_top` faces, and each model names that face its `side`.
  - For each of the vanilla models `minecraft:block/dispenser`, `dropper`, `dispenser_vertical` and `dropper_vertical`, with `front` and `side` its `textures`' `front` and `side` in full: `decide(front, CLIENT_JAR)` is a `TextureDecision.Tint`.
  - Its `factor()` equals `Like(side)`.
- **`deliberateBlanksAndRepurposedTexturesKeepWynncraftsTexture`**: Every source has these, and `same_name` matches most of them. The sponges are Wynncraft's rainbow strips; the three particles for Wynncraft's sprite effects, which retro leaves alone; the two copper layers for worn copper armour, which has no 2013 art.
  - For each of `block/tripwire`, `block/tripwire_hook`, `block/sponge`, `block/wet_sponge`, `block/daylight_detector_top`, `item/barrier`, `item/light_07`, `gui/sprites/container/slot/shield`, `particle/generic_0`, `particle/generic_1`, `particle/sga_k`, `mob_effect/haste`, `mob_effect/mining_fatigue`, `entity/trident/trident`, `entity/iron_golem/iron_golem_crackiness_low`, `entity/equipment/humanoid/copper` and `entity/equipment/humanoid_leggings/copper`, each prefixed `minecraft:`: `decide(id, EVERYTHING_BLANK)` equals `Keep(KEEP_WYNNCRAFT)`.
- **`paintingsAreVanillasWithTheOldBack`**: Paintings are no longer kept: vanilla's classic paintings are 1.7.10's art.
  - Under `CLIENT_JAR`, `painting/bust` decides `Copy(minecraft:painting/bust, VANILLA)`.
  - `sourceOrder("minecraft:painting/back")` has `PROGRAMMER_ART` before `VANILLA`: Programmer Art's back is 1.7.10's.
- **`theirNeighboursAreStillReplaced`**: The keep rows name exactly what they keep. Under `EVERYTHING_BLANK`, where Wynncraft ships everything blank, `same_name` still wins over the automatic keep; a HUD blank retro draws nothing with, which no rule covers, is an automatic keep.
  - `decide("minecraft:mob_effect/strength")` equals `Copy("minecraft:mob_effect/strength", PROGRAMMER_ART)`.
  - `decide("minecraft:entity/iron_golem/iron_golem")` equals `Copy("minecraft:entity/iron_golem/iron_golem", PROGRAMMER_ART)`.
  - `decide("minecraft:entity/equipment/humanoid/iron")` equals `Copy` of the same id from `PROGRAMMER_ART`: only copper keeps Wynncraft's worn armour.
  - `decide("minecraft:gui/sprites/hud/heart/vehicle_full")` equals `Keep(TRANSPARENT)`.
- **`layeredEntitiesAreReplacedWholeOrNotAtAll`**: `decideAll` over eight villager, sheep and wolf textures. Wynncraft ships the villager body and the farmer profession; Programmer Art has the villager body, the sheep body and wool, and the wolf body and collar; vanilla has what the client jar has; Vanilla Tweaks and the three old clients have nothing here.
  - `entity/villager/villager` and `entity/villager/profession/farmer` each equal `Copy(<itself>, VANILLA)` (2 assertions): villagers read vanilla whole.
  - `entity/villager/farmer` is not `Keep(LAYER_GROUP)`: Wynncraft's leftover, which vanilla lacks, is no member, so it breaks nothing.
  - `entity/sheep/sheep`, `entity/sheep/sheep_wool` and `entity/sheep/sheep_wool_undercoat` each equal `Keep(LAYER_GROUP)` (3 assertions): Programmer Art has no undercoat.
  - `entity/wolf/wolf` equals `Copy("minecraft:entity/wolf/wolf", PROGRAMMER_ART)`.
  - `entity/wolf/wolf_collar` equals `Copy("minecraft:entity/wolf/wolf_collar", PROGRAMMER_ART)`.
- **`theMagmaTheMoltenRockReadsIsAnAnimatedStrip`**: The double petrified oak slab and the old double wood slab draw Wynncraft's `variants/molten_rock` and `_0` to `_2`, animated strips; their tint (`PINNED_TINTS`) reads magma, whose `.mcmeta` goes with it, and keeps the strip whole.
  - `onClasspath("minecraft:block/magma", "textures", ".png.mcmeta")` is true.
  - `texture("minecraft:block/magma")`'s height is a multiple of its width: a strip of square frames.
  - Its height is more than its width: more than one frame.

### `ShippedVanillaTweaksTest`

Test: [`ShippedVanillaTweaksTest.java`](../src/test/java/org/wynnvets/retro/manifest/ShippedVanillaTweaksTest.java) · Subject: the art under [`retro/vanilla_tweaks`](../src/client/resources/retro/vanilla_tweaks), against [`retro.yml`](../src/client/resources/retro.yml)

The jar bundles Vanilla Tweaks art, so it must be credited, and it must hold none of the art the 2013 packs already give; that nothing of it ships unused is `ShippedBundledArtTest`'s.

- **`witheredHeartsAreTheVisibleOnesAndNoOtherGuiIsTouched`**: Each of `withered_half`, `withered_full` and their `_blinking` forms decides `Copy(id, VANILLA_TWEAKS)` over `EVERYTHING_BLANK`, with bytes other than vanilla's; `hud/heart/full` still decides `VANILLA`.
- **`theBundleHasNoArtThe2013ArtIsAlreadyIn`**: Programmer Art or vanilla has the 1.7.10 art of these, or an old client takes it, so a Vanilla Tweaks copy would only stand in front of it.
  - For each of `block/cobblestone`, `mossy_cobblestone`, `coal_ore`, `diamond_ore`, `gravel`, `lapis_block`, `crafting_table_front`, `redstone_torch`, `oak_planks`, `ice`, `netherrack`, `lava_still`, `water_still`, `water_overlay` and `entity/signs/oak`, each prefixed `minecraft:`: `inVanillaTweaks(id)` is false.
- **`creditsCarryTheWordingTheTermsRequire`**: `/retro/credits.txt`, read from the classpath as the jar carries it, and `README.md` each contain `Vanilla Tweaks: https://vanillatweaks.net/`.

### `StackSectionsTest`

Test: [`StackSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/StackSectionsTest.java) · Subject: [`StackSections`](../src/client/java/org/wynnvets/retro/manifest/StackSections.java)

The parser's reading of `StackSections`: the stack models, the gear box icons, the outlined icons and the accessory tiers, on small fixtures.

- **`aStackModelRowNeedsItsThreeFields`**:
  - A full row's `item()`, `name()` pattern and `model()` are read.
  - Its `part()` equals `ITEMS`, a row with none.
  - A row with no `name` throws `IllegalArgumentException`.
- **`aStackModelRowCanNameItsPartAndNoOtherName`**:
  - `part: crafting` reads as `CRAFTING`.
  - `part: nope` throws `IllegalArgumentException`.
- **`outlinedIconsTakeTheirGroupsOutlineAndScaleAndAMalformedOneFailsTheParse`**: A row takes its group's `outline` and `scale`; a malformed group fails the parse.
  - A group with `scale: 0.5` and `outline: {pixels: 3, colour: '#191919'}` over `WEAPON_TOME: 'minecraft:item/iron_sword'` gives `outlinedIcons()` equal to `{WEAPON_TOME: OutlinedIcon("minecraft:item/iron_sword", 3, 0x191919, 0.5)}`.
  - An `outline` of 9 pixels, one without a `colour`, one that is a number, no `outline`, no `scale`, a `scale` of 0 or of 1.5, and a type in lower case each throw `IllegalArgumentException`.
- **`gearBoxIconsReadATypeAndAnItemAtTheirGroupsScaleInFileOrder`**: A group of scale 0.75 with `'SPEAR': 'minecraft:iron_shovel'`, then one of 0.5 with `'MASTERY_TOME': 'minecraft:book'`.
  - The entries of `gearBoxIcons()` equal `[SPEAR=GearBoxIcon(minecraft:iron_shovel, 0.75), MASTERY_TOME=GearBoxIcon(minecraft:book, 0.5)]`, in file order.
  - For each of the items `'Spear'` and `'SPEAR TYPE'` (not a gear type's upper-case name), and `'SPEAR'` with `'iron_shovel'` (no namespace), `'minecraft:iron_.*'` (a pattern) or `''` (no item), and for a group with no scale, scale 0 or scale 1.5: parsing `gear_box_icons` with it throws `IllegalArgumentException` (8 assertions).
- **`aTypeInTwoGroupsFailsTheParse`**: Two `gear_box_icons` groups, of scale 0.75 and 0.5, each naming `HELMET`; each group is its own mapping, so YAML's duplicate-key check cannot see the repeat.
  - Parsing it throws `IllegalArgumentException` whose message contains `HELMET is in two groups`.
- **`accessoryArtNeedsTheColourOfItsEmptySlotsOutline`**: A `accessory_tiers` section with art names the colour of its empty slots' outline.
  - `emptyOutline()` equals `0x555555` for `empty_outline: '#555555'`.
  - Without the key, the parse throws `IllegalArgumentException`.
- **`anEmptySlotsInnerLinesAreABrightnessAndOptional`**: `empty_lines_below_luma` is optional.
  - `emptyLinesBelowLuma()` equals 0 without the key and 30 for `30`.
  - `256` throws `IllegalArgumentException`.

### `TextureSectionsTest`

Test: [`TextureSectionsTest.java`](../src/test/java/org/wynnvets/retro/manifest/TextureSectionsTest.java) · Subject: [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java)

The parser's reading of `TextureSections`: the sources, the tints and their likes, the aliases, the mapping rows' order, and the old clients' `old_clients` rows and `old_client_clears` rectangles, on small fixtures.

- **`mappingRowsKeepTheirFileOrder`**: Alias rows come back in file order, which "the first matching row decides" relies on.
  - The rows' patterns equal `["minecraft:block/z", "minecraft:block/a", "minecraft:block/m"]`.
- **`tintRowsReadTheirSourceTintStrengthAndContrastInFileOrder`**: Seven `tints` rows: `'#80c0ff'`; a dark-variant row from `'minecraft:block/$1'`, `{relative_to: 'minecraft:block/$1'}`; `{match: 'minecraft:block/c'}` at strength 0.7; `auto` at strength 0; `auto` at strength 1; `auto` at contrast 0.45; and contrast 2 with no tint.
  - The rows' patterns come back in file order.
  - The first row's `factor()` equals `Colour(0x80C0FF)`.
  - Its `source()` is null: the texture's own id.
  - Its `strength()` equals 1.0: the whole factor by default.
  - The second row's `source()` equals `"minecraft:block/$1"`.
  - Its `factor()` equals `RelativeTo("minecraft:block/$1")`.
  - The third row's `factor()` equals `Match("minecraft:block/c")`.
  - Its `strength()` equals 0.7.
  - The fourth row's `factor()` equals `Auto()`.
  - Its `strength()` equals 0.0.
  - The fifth row's `strength()` equals 1.0: a whole number is read too.
  - The first row's `contrast()` equals 1.0: the contrast kept by default.
  - The sixth row's `contrast()` equals 0.45.
  - The seventh row's `factor()` equals `Unchanged()`: no tint.
  - Its `contrast()` equals 2.0: a whole number, and above 1.
- **`aMalformedTintFailsTheParse`**: Under `'minecraft:block/(x)'`, each of these rows throws `IllegalArgumentException` (18 assertions): a `source` with neither a `tint` nor a `contrast`; `tint: automatic`; `{matches: ...}`; both `match` and `relative_to`; a `match` with no namespace; a `relative_to` naming `$2`, a group the pattern lacks; a `source` naming `$2`; a `source` with no namespace; strength 1.5; strength -0.1; strength `half`; strength `'0.5'`, a quoted string; a strength alone, with neither a `tint` nor a `contrast`; contrast -0.1; contrast `high`; contrast `'0.5'`, a quoted string; contrast `.inf`, beside `auto`; and a contrast beside a `match` with no namespace.
- **`aLikeRowNamesALiteralTextureAndHasNoStrengthOrContrastOfItsOwn`**: A like row first, `'minecraft:block/(front)'` from `'minecraft:block/$1_art'` with `{like: 'minecraft:block/side'}`, then the row it names, `'minecraft:block/side'` with `{match: 'minecraft:block/bricks'}` at strength 0.5 and contrast 0.45.
  - The first row's `factor()` equals `Like("minecraft:block/side")`.
  - Its `source()` equals `"minecraft:block/$1_art"`: a like may have a source.
  - Its `strength()` equals 1.0: none of its own.
  - Its `contrast()` equals 1.0: none of its own.
- **`aMalformedLikeFailsTheParse`**: Fixtures built from `a` (`'minecraft:block/a': `), `likeB` (`{tint: {like: 'minecraft:block/b'}`, left open) and `named` (`'minecraft:block/b': {tint: auto, contrast: 0.5}`), so each fails for its like alone.
  - The control, `a` with `likeB` closed and `named`, parses to 2 `tints()` rows: the like and its row alone parse.
  - Each of these throws `IllegalArgumentException` (12 assertions): the like with its own `contrast: 0.5`; with its own `strength: 1`; naming `minecraft:block/c`, which no row matches; naming `b` with a third row `'minecraft:block/(b|c)'` also matching it; naming `b` whose row is a like of `c` (a chain); a `'minecraft:block/(a|b)'` like naming `b`, which only its own row matches; naming `'minecraft:block/$1'`; naming `'minecraft:block/(b)'`; naming `'block/b'`, with no namespace; naming `''`; naming `5`, not a string; and `like` beside a `match` in one `tint`.
- **`anUnknownSourceFailsTheParse`**: A misspelt source name fails the parse.
  - Parsing `sources` with `'.*': [programmer_art, vanila]` throws `IllegalArgumentException`.
- **`oldClientRowsReadTheirFileOrBlankPerClientInFileOrder`**: `old_clients` with three `'1.7.10'` rows (a literal texture, `'minecraft:block/(\w+)_wool'` taking `'minecraft:blocks/wool_colored_$1'`, and `'minecraft:entity/villager/type/\w+'` set to `blank`), one `'1.9.4'` row, and an `old_client_clears` row of two rectangles.
  - The `'1.7.10'` rows' `textures().pattern()` equal `["minecraft:block/light_gray_wool", "minecraft:block/(\w+)_wool", "minecraft:entity/villager/type/\w+"]`, in file order.
  - The second row's `file()` equals `"minecraft:blocks/wool_colored_$1"`.
  - The third row's `file()` is null: blank.
  - `oldClients().get(MINECRAFT_1_9_4)` has 1 row.
  - `oldClients().get(MINECRAFT_1_8_9)` is null: a client with no rows has no entry.
  - `oldClientClears().get(0).rects()` equals `[Rect(32, 0, 32, 18), Rect(0, 62, 28, 2)]`.
- **`anOldClientsVersionMustBeAnOldClient`**: Under `old_clients`, a version key `vanilla` throws `IllegalArgumentException`, and so does `'1.12.2'`, a client with no `RetroSource`.
- **`anOldClientsFileIsAFullIdWhoseGroupsThePatternHas`**: Under `'1.7.10'`, a row for `'minecraft:block/stone'` throws `IllegalArgumentException` for each of these files (2 assertions).
  - `'blocks/stone'`: no namespace.
  - `'minecraft:blocks/$1'`: it names `$1`, a group the pattern lacks.
- **`anOldClientClearNeedsARectangle`**: Under `old_client_clears`, a row for `'minecraft:entity/villager/villager'` throws `IllegalArgumentException` for each of these (2 assertions).
  - `[]`: no rectangle.
  - `[[0, 0, 0, 4]]`: a rectangle with no width.

## `org.wynnvets.retro.pack`

### `HttpRangesTest`

Test: [`HttpRangesTest.java`](../src/test/java/org/wynnvets/retro/pack/HttpRangesTest.java) · Subject: [`HttpRanges`](../src/client/java/org/wynnvets/retro/pack/HttpRanges.java)

`HttpRanges.of(uri)` reads byte ranges of a remote file, which `ZipDirectory` reads an old client's jar through. The suite pins the checks on what a server answers, against a `LocalHttpServer` (an HTTP server on this machine) serving the ten bytes `0123456789`: only a `206` for exactly the range asked, of exactly its length, is read. `partial(exchange, range, from, to)` answers a `206` whose `Content-Range` says `bytes <range>/10` and whose body is the file's bytes `from` up to `to`. The download itself needs the network and is not tested.

- **`onlyAPartialAnswerForExactlyTheRangeAskedIsRead`**: Four paths: `/ranged` records the request's `Range` header and answers a `206` for `2-5` with bytes 2 to 5; `/whole` answers a `200` with the whole file; `/other` answers a `206` for `3-6` with bytes 3 to 6; `/short` answers a `206` for `2-5` with only bytes 2 to 4.
  - `HttpRanges.of(uri("/ranged")).get(2, 4)` equals bytes 2 to 5 of the file, `2345`.
  - The recorded `Range` header equals `bytes=2-5`: the last byte asked is offset + length - 1.
  - For each of `/whole`, `/other` and `/short`: `HttpRanges.of(uri(path)).get(2, 4)` throws `IOException`: a `200` is not a partial answer, a `206` for another range is not the range asked, and a `206` that sends fewer bytes than asked is not whole.

### `OldClientFetchTest`

Test: [`OldClientFetchTest.java`](../src/test/java/org/wynnvets/retro/pack/OldClientFetchTest.java) · Subject: [`OldClientFetch`](../src/client/java/org/wynnvets/retro/pack/OldClientFetch.java)

`OldClientFetch` works out the files one old client's folder holds: it reads the rows' files out of the client's jar and writes each at today's texture id, cleared or blank as the rows say. The suite runs `fetch` over a jar built in memory by `TestZip` (also used by `ZipDirectoryTest`), which builds zips and records every range read through `HttpRanges`. The jar holds `wool_colored_white`, `water_still` with a `.mcmeta`, and a 64x64 `farmer` villager, all opaque. The rows, built with `ManifestFixtures.oldClientRow`, take wool by pattern, the water, the farmer for `farmer` and `fisherman`, a blank for the villager types, and a file the jar lacks; today's textures are a fixed set of eight ids. The thread that runs `fetch` in the background and the download of the jar need the network and are not tested.

- **`eachFileIsWrittenAtEveryTodaysIdItStandsFor`**: `fetch(...).files()`.
  - Its keys equal the `.png` paths for `block/white_wool`, `block/water_still`, `entity/villager/profession/farmer`, `entity/villager/profession/fisherman` and `entity/villager/type/plains`, and the `.png.mcmeta` of `block/water_still`: black wool has no file of its own and stone no row.
  - The wool's bytes equal the jar's `wool_colored_white`.
  - The water's `.mcmeta` bytes equal the jar's.
  - `emptyRows()` equals `["minecraft:block/gone"]`: the row whose file the jar lacks.
- **`aFileTwoIdsShareIsReadOnce`**: After `fetch`, `zip.reads.size()` is 5: the directory, the wool, the water, its `.mcmeta`, and the farmer once for both villagers.
- **`aClearMakesItsRectangleTransparentAndABlankIsTodaysSize`**: Over the written pixels.
  - The `fisherman` file's alpha at (40, 5) is 0: the hood is cleared by the rectangle `Rect(32, 0, 32, 18)`.
  - Its alpha at (5, 5) is `0xFF`: the head is not.
  - The `type/plains` file is 64 wide and 64 high, today's size.
  - None of its pixels has an alpha other than 0: a blank is fully transparent.
- **`aDirectoryThatIsNotThePinnedOneIsRefused`**: A `Jar` whose directory SHA-1 is `1111...` instead of the zip's.
  - `fetch` throws `IOException`.

### `OldClientsTest`

Test: [`OldClientsTest.java`](../src/test/java/org/wynnvets/retro/pack/OldClientsTest.java) · Subject: [`OldClients`](../src/client/java/org/wynnvets/retro/pack/OldClients.java)

`OldClients` pins each old client's jar on Mojang's server and keeps the files fetched from it in `vetsmod/retro/<minecraft version>/<client version>/<hash>` folders, one folder per client and set of rows. The suite pins which sources have a pinned jar and works the folders under a `@TempDir` standing for the game folder, with a `PNG` of three bytes standing for a texture, written at `assets/minecraft/textures/block/white_wool.png` and `TextureSections` parsed from a one-row fixture for `1.7.10` by `sections(file, clears)`, with optional `old_client_clears` rows. `install(root, sections)` writes that file into the `1.7.10` folder of those rows' `hash` with `AtomicFolders.install`; how a folder is written is `AtomicFoldersTest`'s. The download is not tested.

- **`everyOldClientAndNoOtherSourceHasAPinnedJar`**: `JARS` holds a jar for each old client and no other source.
  - For each `RetroSource`, `OldClients.JARS.containsKey(source)` equals `source.oldClient()`.
- **`aClientIsMissingUntilItsFolderIsInstalledThenItOpens`**: A `1.7.10` row, then `install` of its folder.
  - Before it, `missing(root, sections)` equals `[MINECRAFT_1_7_10]`.
  - Before it, `open(root, sections)` is empty.
  - After `install`, `missing` equals `List.of()`.
  - `open(...)`'s pack for `MINECRAFT_1_7_10` lists `minecraft:block/white_wool` among its texture ids.
- **`newRowsOrClearsMakeANewFolderSoTheClientIsMissingAgain`**: Three sets of rows: `before` takes `minecraft:blocks/wool_colored_white`, `rows` takes `minecraft:blocks/cloth_0`, and `clears` takes `before`'s file with an `old_client_clears` row of `Rect(0, 0, 1, 1)` for `minecraft:block/white_wool`. The folder of `before` is installed.
  - `OldClients.hash(MINECRAFT_1_7_10, before)` is not equal to `hash` of `rows`.
  - `hash` of `before` is not equal to `hash` of `clears`.
  - `missing(root, rows)` equals `[MINECRAFT_1_7_10]`.
  - `missing(root, clears)` equals `[MINECRAFT_1_7_10]`.

### `PackFilesTest`

Test: [`PackFilesTest.java`](../src/test/java/org/wynnvets/retro/pack/PackFilesTest.java) · Subject: [`PackFiles`](../src/client/java/org/wynnvets/retro/pack/PackFiles.java)

`PackFiles` holds where a resource pack keeps what retro reads and writes: the file of each kind of id and back, the `.mcmeta` of a file, and reading a file's bytes. The suite pins the converters and `jsonFiles`.

- **`eachKindOfIdHasItsFile`**: A texture, model or equipment id maps to its file.
  - `textureFile("minecraft:block/stone")` is `minecraft:textures/block/stone.png`.
  - `modelFile("minecraft:item/stick")` is `minecraft:models/item/stick.json`.
  - `equipmentFile("minecraft:iron")` is `minecraft:equipment/iron.json`.
- **`aTextNotAnIdHasNoFile`**: Text that is not an id maps to `null`.
  - `textureFile`, `modelFile` and `equipmentFile` of `"Not An Id"` are each `null`.
- **`theMcmetaSitsBesideItsFile`**: The `.mcmeta` of a file is the file's id plus `.mcmeta`.
  - `mcmeta(minecraft:textures/block/stone.png)` is `minecraft:textures/block/stone.png.mcmeta`.
- **`onlyAPathEndingInJsonIsJson`**: `isJson` tests the extension.
  - True for `minecraft:models/item/stick.json`, false for `stick.png`.
- **`readingGivesTheBytesAndNoSupplierGivesNull`**: `read` returns a supplier's bytes, and `null` for no supplier.
  - `read(() -> new ByteArrayInputStream({1, 2, 3}))` equals `{1, 2, 3}`.
  - `read(null)` is `null`.
- **`aFoldersJsonFilesAreThoseOfThatNamespaceAndFolderAlone`**: `jsonFiles(pack, namespace, folder)` lists only that folder's `.json` files in that namespace.
  - Over `minecraft:models/item/a.json`, `a.png`, `minecraft:models/block/b.json` and `other:models/item/c.json`, `jsonFiles(pack, "minecraft", "models/item")` equals `[minecraft:models/item/a.json]`.

### `RetroPackInjectorTest`

Test: [`RetroPackInjectorTest.java`](../src/test/java/org/wynnvets/retro/pack/RetroPackInjectorTest.java) · Subject: [`RetroPackInjector`](../src/client/java/org/wynnvets/retro/pack/RetroPackInjector.java)

`RetroPackInjector` adds the retro pack to a reload above the highest Wynncraft pack. The suite pins how it tells Wynncraft's pack: by its id's prefix and a file only it has (`isWynncraftPack`), which pack is highest (`highestWynncraftPack`), and `isRetroPack`, over `MemoryPack`s and an empty `RetroPackResources`. Adding the pack to a reload needs a running client and is not tested.

- **`wynncraftsPackIsAServerOrPreloadedPackWithTheProbe`**: A pack is Wynncraft's when its id starts with `server/` or `wynntils_preloaded/` and it holds `minecraft:font/banner/box.json`.
  - `isWynncraftPack` is true for `server/abc` and `wynntils_preloaded/abc` packs with the probe.
  - It is false for a `server/abc` pack without the probe, and for `file/mine.zip` with it.
- **`aPackThatThrowsIsNotWynncrafts`**: A pack that throws on a lookup is not taken for Wynncraft's, and nothing is thrown.
  - `isWynncraftPack` of a `server/abc` pack with the probe whose lookup throws is false.
- **`theHighestWynncraftPackIsChosen`**: The retro pack goes above the highest Wynncraft pack in the list.
  - Over `[vanilla, wynntils_preloaded/abc, mine, server/abc, mine]`, `highestWynncraftPack` is 3.
  - Over `[vanilla, mine]` and over the empty list it is -1.
- **`onlyTheInjectorsOwnPackIsARetroPack`**: The injector's own `RetroPackResources` is a retro pack, and another pack is not, whatever its id.
  - `isRetroPack(new RetroPackResources(Map::of, Map::of))` is true.
  - `isRetroPack(new MemoryPack("retro"))` is false.

### `RetroPackResourcesTest`

Test: [`RetroPackResourcesTest.java`](../src/test/java/org/wynnvets/retro/pack/RetroPackResourcesTest.java) · Subject: [`RetroPackResources`](../src/client/java/org/wynnvets/retro/pack/RetroPackResources.java)

`RetroPackResources` is the retro pack as Minecraft's resource manager sees it: an in-memory pack whose files a generator makes on the first request inside its folders (`textures`, `models`, `items`, `equipment`), plus static files (`lang`) a second supplier reads without generating. The suite pins when generation runs (never while the reload is being created, never for a request outside those folders or in the static one, then once), what is served and listed, and that a failed generation, failed static files, a close, and a close before the first request each leave an empty pack rather than an exception. `pack(generator)` builds a pack with no static files (`Map::of`); the static-file tests pass `langFiles()`, which holds `EN_US` (`minecraft:lang/en_us.json`) and `EN_GB` (`minecraft:lang/en_gb.json`), each holding its own id's UTF-8 bytes. Each test gives the pack a generator over `files()`: `STONE` (`minecraft:textures/block/stone.png`), `STONE_MCMETA` (the `.mcmeta` beside it), `STICK_MODEL` (`minecraft:models/item/wynn/stick.json`), `BLANK` (`vetsmod:textures/item/blank.png`) and `LOOKALIKE` (`minecraft:texturesque/x.png`, which starts with `textures` but is not in that folder), each holding its own id's UTF-8 bytes. `counting(calls, files)` returns them and counts its calls in `calls`; `read(supplier)` reads a supplier's bytes; `listed(pack, type, namespace, path)` collects, sorted, the ids `listResources` hands its output. The failure test reaches `RetroModeManager.latch`, whose chat line fails at test runtime because Wynntils is absent; the pack swallows that failure too. An `@AfterEach` clears the latch through `RetroTestState.clear()` (see `RetroModeManagerTest`), so it never reaches another suite.

- **`nothingIsGeneratedUntilAFileIsAskedFor`**: What the resource manager asks while it builds itself, and what the reload's listeners ask outside the generated folders (the font loader lists `font/` on the render thread; `lang/` is the static folder, empty in this pack), generates nothing; the first request in a generated folder generates, and later ones reuse the files.
  - `getNamespaces(CLIENT_RESOURCES)` equals `{minecraft, wynntils, avomod2, vetsmod}`.
  - `getMetadataSection(ResourceFilterSection.TYPE)` is null.
  - `packId()` equals `"vetsmod/retro"`.
  - `getRootResource("pack.mcmeta")` is null.
  - `generatedFiles()` is false.
  - `calls.get()` equals 0.
  - `listed(CLIENT_RESOURCES, "minecraft", "font")` is empty.
  - `getResource(CLIENT_RESOURCES, minecraft:font/default.json)` is null.
  - `getResource(CLIENT_RESOURCES, minecraft:sounds.json)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "lang")` is empty.
  - `listed(CLIENT_RESOURCES, "minecraft", "")` is empty: the root is outside the folders too.
  - `getResource(CLIENT_RESOURCES, LOOKALIKE)` is null.
  - `calls.get()` equals 0.
  - After `getResource` of `STONE`, `listResources` of `minecraft` `textures` and `getResource` of `STICK_MODEL`: `calls.get()` equals 1.
  - `generatedFiles()` is true.
- **`getResourceServesEachFilesBytesAgainAndAgain`**: A served supplier opens a fresh stream on each call; an absent file and the server pack type give none.
  - `read(stone)` equals `STONE`'s id as UTF-8 bytes, where `stone` is `getResource(CLIENT_RESOURCES, STONE)`.
  - `read(stone)` equals them again.
  - `getResource(CLIENT_RESOURCES, minecraft:textures/block/dirt.png)` is null.
  - `getResource(SERVER_DATA, STONE)` is null.
- **`listResourcesListsEveryFileUnderTheFolderInTheNamespace`**: A listing holds every file under the folder at any depth, in that namespace only, as a folder pack lists one.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures")` equals `{STONE, STONE_MCMETA}`: `LOOKALIKE` is not in the folder.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures/block")` equals `{STONE, STONE_MCMETA}`.
  - `listed(CLIENT_RESOURCES, "minecraft", "models")` equals `{STICK_MODEL}`.
  - `listed(CLIENT_RESOURCES, "vetsmod", "textures")` equals `{BLANK}`.
  - `listed(CLIENT_RESOURCES, "minecraft", "item")` is empty.
  - `listed(SERVER_DATA, "minecraft", "textures")` is empty.
  - `getNamespaces(SERVER_DATA)` is empty.
- **`theEquipmentFolderIsGeneratedLikeTexturesAndModels`**: The equipment asset loader lists `equipment/` on a reload worker, so a request there may generate. `files()` plus `minecraft:equipment/pale_leather.json`.
  - `listed(CLIENT_RESOURCES, "minecraft", "equipment")` equals `{minecraft:equipment/pale_leather.json}`.
  - `calls.get()` equals 1: the listing generated.
  - `getResource(CLIENT_RESOURCES, minecraft:equipment/pale_leather.json)` is not null.
- **`theItemsFolderIsGeneratedLikeTexturesAndModels`**: The model manager's item definition loader lists `items/` on a reload worker, so a request there may generate. `files()` plus `vetsmod:items/retro/minecraft/bow.json`, a `gear_box_icons` copy.
  - `listed(CLIENT_RESOURCES, "vetsmod", "items")` equals `{vetsmod:items/retro/minecraft/bow.json}`.
  - `calls.get()` equals 1: the listing generated.
  - `getResource(CLIENT_RESOURCES, vetsmod:items/retro/minecraft/bow.json)` is not null.
  - `listed(CLIENT_RESOURCES, "minecraft", "items")` is empty: the copies are in vetsmod's namespace only.
- **`aFailedGenerationServesAnEmptyPackAndThrowsNothing`**: A generator that throws `IllegalStateException` leaves an empty pack, is not called again, and stops retro for the session.
  - `RetroModeManager.latchReason()` is null before the first request: no earlier test left the latch set.
  - `getResource(CLIENT_RESOURCES, STONE)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures")` is empty.
  - `getResource(CLIENT_RESOURCES, STONE)` is null again.
  - `calls.get()` equals 1.
  - `generatedFiles()` is false.
  - `RetroModeManager.latchReason()` is not null.
- **`anEmptyGenerationHasNoFiles`**: A generator that returns no files.
  - `getResource(CLIENT_RESOURCES, STONE)` is null.
  - `generatedFiles()` is false.
- **`closeLetsTheFilesGoButRemembersThatThereWereSome`**: After a generation, `close()` empties the pack, while `generatedFiles()`, which the injector reads as the reload ends, stays true.
  - `getResource(CLIENT_RESOURCES, STONE)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures")` is empty.
  - `generatedFiles()` is true.
- **`aPackClosedBeforeItsFirstRequestNeverGenerates`**: A close before any request means the generator never runs.
  - `getResource(CLIENT_RESOURCES, STONE)` is null.
  - `calls.get()` equals 0.
  - `generatedFiles()` is false.
- **`theStaticFilesAreServedWithoutGenerating`**: The language manager reads `lang/` on the render thread, which must never generate; the static supplier is read once, and the generated files never include its files.
  - `read(getResource(CLIENT_RESOURCES, EN_US))` equals `EN_US`'s id as UTF-8 bytes.
  - `listed(CLIENT_RESOURCES, "minecraft", "lang")` equals `{EN_US, EN_GB}`.
  - `getResource(CLIENT_RESOURCES, minecraft:lang/de_de.json)` is null.
  - `listed(CLIENT_RESOURCES, "vetsmod", "lang")` is empty.
  - The generator's call count equals 0.
  - The static supplier's call count equals 1: read once.
  - `generatedFiles()` is false: static files alone do not make the pack live.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures")` equals `{STONE, STONE_MCMETA}`.
  - The generator's call count equals 1.
  - The static supplier's call count is still 1.
- **`aFailedGenerationTakesTheStaticFilesWithIt`**: A pack whose generator throws stays empty, whatever it served before.
  - `getResource(CLIENT_RESOURCES, EN_US)` is not null before the generation.
  - `getResource(CLIENT_RESOURCES, STONE)` is null: the generation fails.
  - `getResource(CLIENT_RESOURCES, EN_US)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "lang")` is empty.
  - `RetroModeManager.latchReason()` is not null.
- **`failedStaticFilesEmptyThePackAndNeverGenerate`**: A static supplier that throws empties the pack before it ever generates, and stops retro for the session.
  - `getResource(CLIENT_RESOURCES, EN_US)` is null.
  - `getResource(CLIENT_RESOURCES, STONE)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "textures")` is empty.
  - The generator's call count equals 0.
  - `generatedFiles()` is false.
  - `RetroModeManager.latchReason()` is not null.
- **`aClosedPackServesNoStaticFiles`**: A close before any request.
  - `getResource(CLIENT_RESOURCES, EN_US)` is null.
  - `listed(CLIENT_RESOURCES, "minecraft", "lang")` is empty.
  - The static supplier's call count equals 0.

### `ZipDirectoryTest`

Test: [`ZipDirectoryTest.java`](../src/test/java/org/wynnvets/retro/pack/ZipDirectoryTest.java) · Subject: [`ZipDirectory`](../src/client/java/org/wynnvets/retro/pack/ZipDirectory.java)

`ZipDirectory` reads a zip a piece at a time: it parses the central directory, then reads one entry per range and checks it against the directory (local header, size and CRC-32). The suite runs it over zips that `TestZip` builds in memory: it adds stored, deflated and extra-field entries in order, hands out the zip's central directory and offset, and serves ranges as `HttpRanges`, recording each as `{offset, length}` in `reads` and throwing for a range past the end.

- **`theDirectoryListsEveryEntryInOrderWithItsSizes`**: A zip with a deflated `a/one.png` and a stored `b/two.png`.
  - The keys of `parse(directory)` equal `["a/one.png", "b/two.png"]`, in order.
  - `a/one.png`'s `method()` equals 8 and its `size()` the length of its bytes.
  - `b/two.png`'s `method()` equals 0 and its `compressedSize()` the length of its bytes.
  - `a/one.png`'s `offset()` equals 0: the first entry starts the zip.
- **`anEntryIsReadWholeInOneRange`**: The same zip, read with `read(entry, ranges, directoryOffset)`.
  - Each entry's bytes equal what was put in.
  - `zip.reads.size()` equals 2: one range per entry.
  - The last range ends at `directoryOffset`: no range reaches past the entries.
- **`aLocalExtraFieldLongerThanTheSlackTakesASecondRange`**: A deflated entry with a 200-byte local extra field.
  - `read` returns its bytes.
  - `zip.reads.size()` equals 2: the first range, sized for a short extra field, missed part of the data.
- **`anEntryWhoseBytesAreNotTheDirectorysIsRefused`**: A stored `b/two.png` whose first data byte is flipped after the directory is parsed.
  - `read` throws `IOException`.
- **`bytesThatAreNotACentralDirectoryAreRefused`**: Both throw `IOException`.
  - `parse` of `{1, 2, 3, 4}`.
  - `parse` of 60 zero bytes.

## `org.wynnvets.retro.pack.generate`

### `BundledArtTest`

Test: [`BundledArtTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/BundledArtTest.java) · Subject: [`BundledArt`](../src/client/java/org/wynnvets/retro/pack/generate/BundledArt.java)

`BundledArt` opens the art the jar bundles, as the pack of one source: Vanilla Tweaks', alone, since vetsmod's own panorama is downloaded. The suite reads a real texture of it through `RetroSources`: the withered heart `minecraft:gui/sprites/hud/heart/withered_full` (`SAMPLE`) for `VANILLA_TWEAKS`.

Asserting helpers:

- **`assertReads`**: Given a folder `root` and the bytes `png` of the sample's file: opens `RetroSources` with `BundledArt.open(root)` as the `VANILLA_TWEAKS` pack and an empty vanilla `MemoryPack`. `has(VANILLA_TWEAKS, SAMPLE)` is true and `has(VANILLA, SAMPLE)` false; `read(VANILLA_TWEAKS, <SAMPLE's file>)` equals `png`; `read(VANILLA_TWEAKS, minecraft:textures/block/stone_nothing.png)` is `null`.

Tests:

- **`theArtIsReadFromItsFolder`**: `assertReads` over the classpath folder `BundledArt.ROOT`, as in a development run, with the bytes of the sample's file in it.
- **`theArtIsReadFromInsideAZip`**: `assertReads` over a temporary zip's file system, with the sample's file at `BundledArt.ROOT`, as in the mod's jar.
- **`outsideARunningGameThereIsNoArtToFindAndNothingThrows`**: `open()` is empty with no vetsmod mod container under JUnit.

### `DrawnArtTest`

Test: [`DrawnArtTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/DrawnArtTest.java) · Subject: [`DrawnArt`](../src/client/java/org/wynnvets/retro/pack/generate/DrawnArt.java), [`TextureStep`](../src/client/java/org/wynnvets/retro/pack/generate/TextureStep.java)

With a part off, `TextureStep` asks `DrawnArt` which textures the on parts draw and which the off parts leave as Wynncraft's, so that shared art follows what is on the screen. The suite runs it over rule-file fixtures and `MemoryPack`s, one for vanilla, the only source, and one for Wynncraft above it. `RULES` gives `weapons`, `crafting`, `potions` and `items` their ids, with the catch-all of `items` last.

- **`gen`**: Helper: a generation over `RULES` and more rows, with the given parts on.
- **`only`**: Helper: just the given parts.
- **`shipped`**: Helper: a texture vanilla has and Wynncraft ships, so a copy of it is always written.
- **`model`**: Helper: a model in Wynncraft's item folder, with its JSON.
- **`vanillaItem`**: Helper: a flat vanilla item: its item definition, its model and that model's one texture.
- **`file`**: Helper: a written file's bytes.
- **`withOnlyWeaponsOnTheArtTheirStubsDrawIsStillReplaced`**: `item/iron_shovel` is owned by `items`, off, and a spear's stub draws it.
  - `item/iron_shovel` is written.
  - `item/feather` is not.
  - Its decision equals `Keep(PART_OFF)`.
  - `PARTS_OFF` is 1.
  - `skipped` is empty.
- **`anOffPartsOwnArtStaysWynncraftsThoughItemsIsOn`**: An ingredient model parents `item/gold_nugget`, with `crafting` off.
  - `item/gold_nugget` is not written.
  - `item/feather`, which nothing off draws, is.
- **`anOnPartDrawingTheSameArtReplacesItEverywhere`**: With `weapons` and `items` on, an ingredient off and a spear on both draw `item/iron_shovel`, which is written.
- **`aModelsOwnTexturesAreFollowedThroughItsParents`**: A model with a namespaced value, a value with no namespace, a `#` reference and the object form of a texture, parenting a vanilla model with one more, whose own parent is `builtin/generated`, with `crafting` off.
  - `off` equals the four textures, in full.
  - `on` is empty.
- **`aModelsSlotHidesTheSameSlotOfItsParent`**: A model over a parent's `top`, `bottom` and `side`, naming its own `top` and pointing `bottom` at it, with `crafting` off: `off` equals its own `top` and the parent's `side`, without the parent's `top` or `bottom`.
- **`aModelsParticleIsNotArtItDraws`**: One model whose parent has only a `particle`, another with a `layer0` and a `particle`, with only `crafting` on: `on` equals the `layer0`.
- **`aStubbedModelThatIsOffDrawsItsOwnArtAndOnItsStubs`**: A model an `item_models` row stubs, with its own art.
  - With `crafting` off, `off` equals its own art.
  - `on` is empty.
  - With only `crafting` on, `on` equals the stub's art and not what its own model names.
  - `off` is empty.
- **`aStubOfAModelDrawsThatModelsTextures`**: A rune's `{model: 'minecraft:item/music_disc_wait'}` stub gives `on` equal to `item/music_disc_wait`.
- **`aPotionsStubDrawsTheBottle`**: A `potions` row gives `on` equal to `item/potion`.
- **`whatGearBoxesDrawByCodeIsTheirsWhileTheyAreOn`**: A `gear_box_icons` row of `minecraft:iron_helmet`.
  - With only `gear_boxes` on, `on` equals `item/iron_helmet` and `item/enchanted_book`.
  - With only `items` on, `on` is empty.
- **`aStackModelsTargetIsItsRowsPartsWhileThatIsOn`**: A `stack_models` row with `part: crafting` and the model `minecraft:nether_star`.
  - With only `crafting` on, `on` equals `item/nether_star`.
  - With only `items` on, `on` is empty.
- **`anItemDrawsEveryModelItsDefinitionCanPick`**: A definition of a `range_dispatch` over two models and a `special` fallback with a `base`: `itemArt` equals all three models' textures.
- **`anItemThatCannotBeReadDrawsNothing`**:
  - `itemArt` of an item with no definition is empty.
  - `itemArt` of an item whose definition is broken is empty.
  - `skipped` has 1 line: the broken one's.
- **`everyItemTheCodeDrawsHasArtInTheClientJar`**: Against the client jar, for every `gear_box_icons` item, `stack_models` target and `GLINTING_BOOK`.
  - `itemArt` is not empty.
  - `skipped` is empty.
- **`theClockDrawsAllItsFrames`**: Against the client jar, the clock has no model of its own name: `itemArt` holds `item/clock_00` and `item/clock_63`.
- **`theShieldDrawsItsRenderersArtAndNotItsModelsParticle`**: Against the client jar.
  - `itemArt` of `minecraft:shield` equals `entity/shield/shield_base_nopattern`, without `block/dark_oak_planks`.
  - The jar has that texture.
- **`whatTheShippedPartsDrawByCodeIsOnWithoutTheirOwners`**: The real rule file against the client jar.
  - With only `crafting` on, `on` holds `SHIELD_ART`: the shields among the ingredients.
  - With only `gear_boxes` on, `on` holds `SHIELD_ART` and `item/clock_00`: the Allegiance tome's shield and the bracelet box's clock.
  - With only `hud` on, `on` is empty.
- **`aModelThatCannotBeReadAddsNothingAndCostsNoOther`**: An unreadable model, a broken one, one whose parent is gone and a fine one, with `crafting` off.
  - `off` equals the fine one's art.
  - `skipped` has 2 lines: the unreadable and the broken; a file that is gone is none.
- **`aCycleOfParentsEnds`**: `off` equals both models' art, each in a slot of its own, for two models that parent each other.
- **`withEveryPartOnNothingIsWalkedAndTheRulesDecide`**: Every part on, over an unreadable model.
  - `skipped` is empty: no model was read.
  - `out.decisions` equals `{"minecraft:item/feather": Copy("minecraft:item/feather", VANILLA)}`: the `same_name` copy, with no part's decision over it.
  - `counts` has no `PARTS_OFF`.
  - The texture is written.
- **`withAPartOffTheModelsAreWalked`**: The same packs with `tools` off: the first skipped line names the unreadable model.

### `GenerationStepsTest`

Test: [`GenerationStepsTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/GenerationStepsTest.java) · Subject: [`RetroPackGenerator`](../src/client/java/org/wynnvets/retro/pack/generate/RetroPackGenerator.java), [`GeneratedItemWriter`](../src/client/java/org/wynnvets/retro/pack/generate/GeneratedItemWriter.java), [`StubWriter`](../src/client/java/org/wynnvets/retro/pack/generate/StubWriter.java)

Each generation step run alone, or in `RetroPackGenerator.STEPS`' order, over rule-file fixtures and two packs held in memory (`vanilla`, the only source, and `wynncraft`, above it). Images go through Minecraft's own PNG decoder, as in play. The sections are: the order, `TextureStep`, the copies, textures at their live size, generated items, and the stubs. The helpers `run`, `file`, `text`, `image` and `count` run a step over a fixture and read its `PackOutput`.

- **`theStepsRunInTheOrderTheirFilesNeed`**: The constraints `STEPS`' order has to meet, not the list itself: a stub resolves what earlier steps wrote, and a later step's file replaces an earlier one's at the same path.
  - For each of the texture, Wynncraft copy, source copy, blank, Wynntils texture and accessory steps: `STEPS` contains it, and it comes before `ModelStubStep`.
  - `ModelStubStep` comes before `BlockModelStep`.
  - `STEPS` contains `EquipmentStep`, `ItemDefinitionStep` and `OutlinedIconStep`, the steps that read no other step's files.
  - `TextureStep` comes before `BlankTextureStep`: a blank texture outranks the texture rules' file.
  - `TextureStep` comes before `WynntilsTextureStep`: a Wynntils texture outranks the texture rules' file.
- **`aStubResolvesTheAccessoryAnEarlierStepWrote`**: An ingredient row that parents a generated accessory is written when the accessory step ran first.
  - `nose_ring.json` is `{"parent":"vetsmod:item/retro/accessory/ring_iron"}`, and nothing is skipped.
- **`theSameStubBeforeTheAccessoryIsSkipped`**: The same two steps in the other order skip the stub, which is what the order prevents.
  - `nose_ring.json` is absent.
  - `skipped` is the one line that the stub needs `vetsmod:models/item/retro/accessory/ring_iron.json`, which is missing.
- **`aBlankTextureReplacesTheTextureRulesFile`**: A later step's file wins at the same path.
  - With `same_name` copying `block/a` and `blank_textures` naming it, a full run of the steps leaves `block/a.png` fully transparent (`get(0, 0)` equals 0).
- **`aFullGenerationOverEmptyPacksThrowsNothingAndRecordsItsReport`**: `RetroPackGenerator.generate()` over packs holding nothing returns no files and records the report.
  - The files map equals `Map.of()`.
  - `RetroModeManager.lastReport()` has Wynncraft pack `wynncraft`, sources `[VANILLA]` and a non-empty `skipped`.
- **`aSameNameCopyTakesTheSourcesPngAndTheMcmetaBesideIt`**: A `same_name` copy is the source's bytes plus its `.mcmeta`.
  - `block/a.png` equals the vanilla PNG and `block/a.png.mcmeta` the vanilla `.mcmeta`.
  - `SAME_NAME` is 1 and `MCMETA` is 1, and the texture has a decision.
- **`aVanillaCopyOfATextureWynncraftDoesNotShipIsLeftOut`**: Vanilla's texture that Wynncraft does not ship is not copied.
  - No file is written and `UNCHANGED` is 1.
- **`anAliasCopiesItsTargetUnderTheTexturesOwnId`**: An alias writes its target's bytes at the aliased texture's file.
  - `block/a.png` equals the PNG of `block/b` and `ALIASES` is 1.
- **`aTextureNoRuleReplacesCountsOnlyWhenWynncraftShipsIt`**: `NO_RULE` counts Wynncraft's textures only.
  - With one vanilla texture and one Wynncraft texture and no rule, `NO_RULE` is 1.
- **`aFileThatCannotBeReadCostsOnlyItsOwnRow`**: An unreadable source file skips its row and the others still run.
  - `skipped` is `could not read minecraft:block/a from vanilla (java.io.IOException: cannot read)`.
  - `block/b.png` is written.
- **`aTintMultipliesItsSourceAndRecordsItsFactors`**: A `#FF0000` tint of a grey texture gives red, with the source's `.mcmeta`, and the factors are recorded.
  - Pixel `(0, 0)` equals `0xFF800000`.
  - The `.mcmeta` equals the source's.
  - `tintFactors` for the texture equal `[1.0, 0.0, 0.0]` and `TINTS` is 1.
- **`aLikeTintMakesTheChangeOfTheRowItNames`**: A `like` row applies the named row's factors to its own source.
  - With `block/a` tinted `#FF0000` and `block/b` `{like: block/a}` over a `0xFF404040` source, `b`'s pixel equals `0xFF400000` and its factors equal `[1.0, 0.0, 0.0]`.
- **`aTintWhoseSourceIsMissingLeavesWynncraftsAndIsReported`**: A tint no source can start from writes nothing.
  - No file is written, and `skipped` is `no source has a texture the alias or tint for minecraft:block/a reads`.
- **`aTintThatCannotBeMeasuredIsReported`**: An `auto` tint of a fully transparent source cannot be measured.
  - No file is written; one skipped line starts `the tint for minecraft:block/a (`.
- **`anImageEditPaintsItsSamplesColourAndIsRecorded`**: A fill paints the colour at its sample pixel and is recorded.
  - Pixel `(0, 0)` equals `0xFF112233`.
  - `imageEdits` for the texture equals `[Rect(0, 0, 1, 1)]` and `IMAGE_EDITS` is 1.
- **`anImageEditItsPaletteRefusesLeavesTheCopyAsItIs`**: A fill whose palette the rectangle fails, and one that samples outside the texture, leave the copy alone and say why.
  - Pixel `(0, 0)` is still the grey, and `imageEdits` has no entry.
  - `skipped` has the layout-changed line and the `samples a pixel outside the texture` line.
- **`anImageEditOfAKeptOrMissingTextureIsReported`**: An image edit on a kept texture or on one no pack has is reported.
  - `skipped` equals `image_edits for minecraft:block/a: it is kept (KEEP_WYNNCRAFT)` and `image_edits for minecraft:block/gone: no pack has it`.
- **`aWynncraftCopyTakesThePngAndTheMcmetaOfOnePack`**: A `wynncraft_copies` row takes the PNG and the `.mcmeta` of the pack that shows the texture (Wynncraft's), not a lower pack's `.mcmeta`.
  - `vetsmod:textures/block/retro/a.png` and `.mcmeta` equal Wynncraft's.
  - `wynncraftCopies` equals `{vetsmod:block/retro/a}`, `WYNNCRAFT_COPIES` is 1.
  - `skipped` is `Wynncraft has no minecraft:block/gone to copy to vetsmod:block/retro/b`.
- **`aSourceCopyTakesTheSourcesFilesAsTheyAre`**: A plain `source_copies` row copies the PNG and `.mcmeta` unchanged.
  - Both files equal vanilla's, `SOURCE_COPIES` is 1.
  - `skipped` is `no source has minecraft:block/gone to copy to vetsmod:block/retro/b`.
- **`aSourceCopyWithARecipeIsInItsRowsColour`**: A row naming a recipe writes the art in the row's colour.
  - With a `scale_from #808080` recipe and the colour `#FF0000`, a `0xFF808080` texture becomes `0xFFFF0000`.
- **`aBlankTextureIsTransparentAtItsLiveSize`**: A `blank_textures` entry is written fully transparent at the live texture's size.
  - A 3x5 live texture gives a 3x5 image whose pixel `(2, 4)` equals 0; `BLANK_TEXTURES` is 1.
  - `skipped` is `no pack has minecraft:block/gone to blank`.
- **`aWynntilsTextureDrawsItsFramesOneAboveTheOther`**: Two frames are stacked top to bottom at the live size.
  - A 4x8 live texture gives a 4x8 image; its top-left pixel is the first frame's colour (`0xFF111111`) and `(0, 7)` the second's (`0xFF222222`).
  - `WYNNTILS_TEXTURES` is 1.
- **`aWynntilsTextureThatCannotBeDrawnIsReported`**: A texture the frames cannot share, whose source is missing, or that no pack has, writes nothing and says why.
  - No file is written.
  - `skipped` is `wynntils:odd is 5 pixels high, which 2 frames cannot share`, `no source has minecraft:gui/gone to draw wynntils:even` and `no pack has wynntils:absent to draw again`.
- **`eachAccessoryTierAndTheEmptySlotIsAGeneratedItem`**: A type with art gets one generated item per tier plus `_empty`; a type whose art is missing is reported.
  - `generatedItems` equals `retro/accessory/ring_empty`, `ring_gold` and `ring_iron`; `ACCESSORY_TIERS` is 3.
  - `ring_empty`'s pixel equals `empty_outline`'s colour, `0xFF123456`.
  - The gold and iron textures' pixels are the tiers' ramp colours `0xFFFF0000` and `0xFF00FF00`.
  - `skipped` is `Wynncraft has no minecraft:wynn/gone for its accessories`.
- **`aGeneratedItemIsATextureAModelOfItAndADefinitionOfThat`**: `GeneratedItemWriter.write` writes three files and records the item.
  - The files are the texture, the flat model of it and the item definition of that, with the exact JSON texts.
  - `generatedItems` equals `{vetsmod:retro/a}` and `OUTLINED_ICONS` is 1.
- **`anOutlinedIconGrowsByItsOutlineAndArtTheSourcesLackIsReported`**: An outlined icon is its art with the outline around it.
  - A 2x2 grey source with a one-pixel outline gives a 4-wide icon whose `(0, 1)` is the outline colour `0xFF191919` and `(1, 1)` the art's grey.
  - `generatedItems` equals `{vetsmod:retro/icon/spear}`; `skipped` is `nothing has minecraft:item/gone for an outlined icon`.
- **`anItemModelStubDrawsItsRowsArtOnItsTintProofParent`**: A texture row's stub names its tint-proof parent and fills `art`.
  - The model file is `{"parent":"<the stub's parent>","textures":{"art":"minecraft:item/stick"}}`.
  - `modelIds` is the model, `stubbed` contains it, `ITEM_MODELS` is 1.
- **`aStubNamingAMissingFileIsReportedAndNotWritten`**: A stub whose art does not resolve is not written.
  - No file, `stubbed` empty, `modelIds` still lists the model.
  - `skipped` is `the stub for minecraft:item/wynn/x needs minecraft:textures/item/stick.png, which is missing`.
- **`anIngredientStubNamesItsItemModelAndAStemWynncraftLacksIsReported`**: An ingredient's stub is `{"parent": <item model>}`; a row for a stem Wynncraft lacks is reported.
  - `egg.json` is `{"parent":"minecraft:item/egg"}` and `INGREDIENTS` is 1.
  - `skipped` is `Wynncraft has no ingredient model gone`.
- **`potionStubsShareOneTintedLiquid`**: The Wynncraft and Avomod models of a family share one pre-tinted liquid texture.
  - With `SourceCopyStep` run before `ModelStubStep`, as `STEPS` runs them: the liquid's pixel equals `0xFF385DC6`.
  - Both stubs equal `{"parent":"vetsmod:item/retro/tinted_potion","textures":{"liquid":"vetsmod:item/retro/potion/mana"}}`.
  - `SOURCE_COPIES` is 1, `POTIONS` is 2 and nothing is skipped.
  - `unstubbedAvomod` equals `Set.of()`: Avomod's potion has its stub.
- **`aPotionWhoseLiquidIsMissingIsReportedPerStub`**: When no source has the liquid's art, that is reported once and each stub that needs it is skipped.
  - No file; `skipped` has the one `no source has minecraft:item/potion_overlay to copy to` line then a `needs ..., which is missing` line for each of the two stubs.
  - `unstubbedAvomod` equals `{avomod2:item/potion_mana}`: Avomod's art stands for it, so its stack draws the plain item.
- **`anAvomodModelOfAPartOffIsNeitherStubbedNorLeftAsAvomods`**: The mana potion fixture, its liquid's art present, with `items` (which owns `avomod2:item/.*` in `genWithOff`'s fixture) off; `SourceCopyStep` then `ModelStubStep`.
  - `avomod2:models/item/potion_mana.json` has no file.
  - `unstubbedAvomod` equals `Set.of()`: the part off leaves Avomod's art alone.
- **`aBlockModelRowThatIsNoIdIsOneSkippedLineAndTheRestStillRun`**: `ManifestYaml.literalId` takes a key with a capital, which only `Identifier` refuses.
  - `skipped` is `not a model id: minecraft:block/Redstone_torch`, and the next row's `torch.json` is written.
- **`aBlockModelStubOfOurOwnModelNeedsTheTexturesThatModelNames`**: A `block_models` stub of a vetsmod model is written only once the textures that model names resolve.
  - Without the texture, no file, and `skipped` is `the stub for minecraft:block/torch needs vetsmod:textures/block/retro/art.png, which is missing`.
  - With it, `torch.json` is `{"parent":"vetsmod:block/retro/candle"}` and `BLOCK_MODELS` is 1.
- **`aBlockModelStubOfOurOwnModelReadsASpriteAndNeedsNoParticle`**: A vetsmod model with a slot in the object form and a `particle` no pack has.
  - Without the sprite's texture, the one line says the stub needs it, and does not name the particle.
  - With it, `BLOCK_MODELS` is 1.
- **`aBlockModelStubOfAnUnreadableModelOfOursIsSkipped`**: A vetsmod model that is not JSON is skipped, with two lines.
  - No file; the first line starts `could not read the textures vetsmod:block/retro/candle names`, the second says the stub needs the model's `.unreadable` marker, which is missing.
- **`anEquipmentRowTakesVanillasFileForItsAsset`**: A mapped asset is replaced by vanilla's file, byte for byte; `keep` and unmapped assets write nothing.
  - `pale_iron.json` equals vanilla's `iron.json`; one file in all; `EQUIPMENT` is 1.
  - `equipmentIds` lists `hidden`, `pale_gold` and `pale_iron`.
  - `skipped` is `vanilla has no equipment asset minecraft:gold for minecraft:pale_gold`.
- **`anItemDefinitionIsCopiedUnderOurOwnId`**: A `gear_box_icons` item's vanilla definition is copied byte for byte to `vetsmod:items/retro/<namespace>/<item>.json`.
  - The copy equals vanilla's `iron_helmet.json`, `copiedItems` is `{minecraft:iron_helmet}` and `ITEM_DEFINITIONS` is 1.
  - `skipped` is `vanilla has no item definition for minecraft:gone`.
- **`genWithOff`**: Helper: a generation with one part off, over a `parts` fixture that gives `blocks`, `armour`, `screens`, `hud` and `items` their ids (`items` owns Wynncraft's `minecraft:item/wynn/` models and Avomod's `avomod2:item/` ones).
- **`aTextureOfAPartOffStaysWynncraftsCountedAndUnreported`**: `same_name` over a block texture and a GUI one, both shipped, with `blocks` off.
  - The block texture has no file.
  - The GUI one is copied.
  - `PARTS_OFF` is 1.
  - `SAME_NAME` is 1.
  - `skipped` is empty.
- **`anImageEditOfATextureAPartLeftOutIsNoSkippedLineAndPaintsNothing`**: An `image_edits` row on the inventory with `screens` off.
  - `skipped` is empty.
  - `imageEdits` is empty, so the hover rule has nothing to make inert.
  - `PARTS_OFF` is 1.
- **`aModelOfAPartOffHasNoStubAndIsStillListed`**: An `item_models` row with `items` off.
  - The model has no file.
  - `modelIds` lists it.
  - `stubbed` is empty.
  - `skipped` is empty.
- **`aBlockModelOfAPartOffHasNoStub`**: A `block_models` row with `blocks` off.
  - `files` is empty.
  - `BLOCK_MODELS` is 0.
- **`withArmourOffNoEquipmentAssetIsReplacedAndEachIsStillListed`**: An `equipment` row with `armour` off.
  - `files` is empty.
  - `equipmentIds` lists `minecraft:pale_iron`.
- **`aBlankOrWynntilsTextureOfAPartOffIsNotDrawn`**: A `blank_textures` row with `hud` off, and a `wynntils_textures` row with `screens` off.
  - For each: `files` is empty.
  - For each: `PARTS_OFF` is 1.
- **`theSummaryNamesThePartsOffOnlyWhenThereAreAny`**: A generation's report, and a copy of it with `mobs` and `hud` off.
  - `partsOff()` is empty.
  - `summary()` does not say `parts off`.
  - The copy's `summary()` ends `, parts off: mobs, hud`.

### `ModelJsonTest`

Test: [`ModelJsonTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/ModelJsonTest.java) · Subject: [`ModelJson`](../src/client/java/org/wynnvets/retro/pack/generate/ModelJson.java)

`ModelJson` writes the small JSON files the generator emits, and reads what a model's file names. The suite pins each file's exact text, as Minecraft's loaders read it, and what `read` and `drawn` answer.

- **`aParentOnlyModelNamesItsParentAndNothingElse`**: A model that only names a parent.
  - `parentOnly("minecraft:item/egg")` is `{"parent":"minecraft:item/egg"}`.
- **`aModelWithATextureFillsItsParentsSlot`**: A model that fills one texture slot of its parent.
  - `withTexture("vetsmod:item/p", "art", "minecraft:item/stick")` is `{"parent":"vetsmod:item/p","textures":{"art":"minecraft:item/stick"}}`.
- **`aGeneratedItemIsFlatOverItsLayerZero`**: The model of a generated item parents `minecraft:item/generated` with the art as `layer0`.
  - `generatedItem("vetsmod:item/a")` is `{"parent":"minecraft:item/generated","textures":{"layer0":"vetsmod:item/a"}}`.
- **`anItemDefinitionDrawsItsModel`**: An item definition that draws one model.
  - `itemDefinition("vetsmod:item/a")` is `{"model":{"type":"minecraft:model","model":"vetsmod:item/a"}}`.
- **`aModelsFileNamesItsSlotsAndItsParent`**: A model with a texture, a `#` reference and the object form of a texture.
  - `parent()` equals its parent.
  - `slots()` equals the three slots, the object form as its `sprite`.
- **`aModelWithNeitherNamesNothing`**: `{}`.
  - `parent()` is null.
  - `slots()` is empty.
- **`whatAModelDrawsFollowsItsReferencesAndLeavesItsParticleOut`**: `drawn`.
  - A texture, a reference to it and a `particle` give the one texture.
  - A slot referring to `particle` gives the particle's texture, since it does draw it.
  - A `particle` alone gives nothing.
- **`aReferenceThatLeadsNowhereDrawsNothing`**: `drawn`.
  - A reference to a slot that is not there gives nothing.
  - Two slots referring to each other give nothing: the loop ends.

### `PackOutputTest`

Test: [`PackOutputTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/PackOutputTest.java) · Subject: [`PackOutput`](../src/client/java/org/wynnvets/retro/pack/generate/PackOutput.java)

`PackOutput` holds what one generation has made so far (its files, counts and skipped lines) and the shape every row of a step shares: check the row's ids, try the row, and turn anything that goes wrong into one skipped line. The suite pins that shape and the writing of a texture.

- **`whatARowThrowsIsOneSkippedLineNamingItsCause`**: `attempt` turns a row's exception into one skipped line and the next row still runs.
  - After an `IOException("gone")` and an `IllegalStateException("bad")`, `skipped` equals `could not read a (java.io.IOException: gone)` and `could not read b (java.lang.IllegalStateException: bad)`.
  - A third row that counts `ALIASES` ran: the count is 1.
- **`anAttemptThatAnswersFallsBackWhenItThrows`**: The answering form returns its value, or its fallback and one skipped line.
  - A body answering `made` returns `made` and skips nothing.
  - A body throwing `IOException("gone")` returns `fallback`, with the one skipped line `failed (java.io.IOException: gone)`.
- **`anErrorIsNotARowFailure`**: Only an `Exception` is a row's failure; an `Error` goes on to `RetroPackResources`.
  - An `AssertionError` thrown in `attempt` propagates.
- **`aRowsIdThatIsNoTextureIdIsReportedOnce`**: `textureFile` maps an id, or reports a text that is none.
  - `textureFile("minecraft:block/a")` is `minecraft:textures/block/a.png` and skips nothing.
  - `textureFile("Not An Id")` is `null` and skips `not a texture id: Not An Id`.
- **`aCopysFilesNeedBothIdsAndItsLineNamesBoth`**: `copyFiles(from, to)` needs both ids.
  - Two valid ids give a `CopyFiles` of the two files and skip nothing.
  - A bad `from` or a bad `to` gives `null`, with the skipped lines `not a texture id: Not An Id for vetsmod:b` and `not a texture id: minecraft:a for Not An Id`.
- **`aTextureIsCountedAndItsMcmetaGoesBesideIt`**: `writeTexture` stores the PNG, the `.mcmeta` beside it, and counts both.
  - The files hold the PNG at `vetsmod:textures/a.png` and the `.mcmeta` at `vetsmod:textures/a.png.mcmeta`.
  - The counts are `ALIASES` 1 and `MCMETA` 1.
- **`aTextureWithNoMcmetaWritesOneFile`**: With no `.mcmeta`, one file is written and `MCMETA` is not counted.
  - `files.size()` equals 1, and the counts have no `MCMETA`.

### `RetroPackGeneratorTest`

Test: [`RetroPackGeneratorTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/RetroPackGeneratorTest.java) · Subject: [`RetroPackGenerator`](../src/client/java/org/wynnvets/retro/pack/generate/RetroPackGenerator.java)

`RetroPackGenerator.staticFiles` answers the language files from the rule file alone. The suite pins them; `GenerationStepsTest` covers the generation.

- **`eachLocaleGetsOneLanguageFileHoldingEveryString`**: `langFiles(Lang(["en_us", "en_gb"], {container.inventory: Inventory, menu.game: Game Menu}))`.
  - The keys equal `[minecraft:lang/en_us.json, minecraft:lang/en_gb.json]`, in the section's order.
  - For each file: the JSON object's `size()` equals 2.
  - Its `container.inventory` equals `"Inventory"`.
  - Its `menu.game` equals `"Game Menu"`.
- **`noStringsMeansNoFiles`**: An empty file would still be a language file, so none is written.
  - `langFiles` with locales but no strings is empty.
  - `langFiles` with strings but no locales is empty.
- **`theStaticFilesAreTheRealLangSections`**: `staticFiles()` against `RetroManifest.load().assets().lang()`.
  - The number of files equals the number of locales.
  - For each locale: the JSON object of `minecraft:lang/<locale>.json` has as many entries as the section has strings.
- **`theStaticFilesFollowTheScreensPart`**: `staticFiles(lang, screens)` over one locale and one string.
  - With `screens` on, it has one file.
  - With it off, it is empty.

### `RetroSourcesTest`

Test: [`RetroSourcesTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/RetroSourcesTest.java) · Subject: [`RetroSources`](../src/client/java/org/wynnvets/retro/pack/generate/RetroSources.java)

`RetroSources` is the packs the generator copies art from, one per `RetroSource`. The suite pins it over `MemoryPack`s and a `ListedPack` that stands for the client's pack list.

- **`eachSourceAnswersForItsOwnTextures`**: Each source lists and reads its own pack's textures.
  - `present()` equals `[PROGRAMMER_ART, VANILLA]`.
  - `has(VANILLA, "minecraft:block/a")` is true and `has(PROGRAMMER_ART, "minecraft:block/a")` false.
  - `textureIds()` is both packs' textures.
  - `read(PROGRAMMER_ART, block/b.png)` returns the bytes and `read(VANILLA, ...)` of it `null`.
- **`closingClosesEveryPackButVanilla`**: `close()` closes the `programmer_art` pack and the bundled art, not Minecraft's vanilla pack.
  - After `close()`, the art and tweaks packs' `closed()` are true and the vanilla pack's is false.
- **`theBundledArtAnswersAsASourceOfItsOwn`**: With a tweaks pack, `present()` equals `[VANILLA_TWEAKS, VANILLA]`, and `has` and `read` answer for its texture.
- **`theOldClientsAnswerFirstAndAreClosedWithTheRest`**: `open(null, Map.of(VANILLA_TWEAKS, tweaks, MINECRAFT_1_7_10, old), vanilla)`, where `old` holds `minecraft:block/white_wool`.
  - `present()` equals `[MINECRAFT_1_7_10, VANILLA_TWEAKS, VANILLA]`: the old client comes first.
  - `has(MINECRAFT_1_7_10, "minecraft:block/white_wool")` is true and `has(MINECRAFT_1_8_9, ...)` of it false: a client with no folder has nothing.
  - After `close()`, `old.closed()` is true and `vanilla.closed()` false.
- **`aMissingOrBrokenProgrammerArtPackLeavesVanillaAlone`**: A `programmer_art` pack that is absent or cannot be opened leaves vanilla as the only source.
  - `open(null, Map.of(), vanilla).present()` and `open(new ListedPack(null), Map.of(), vanilla).present()` each equal `[VANILLA]`.
  - Reading `PROGRAMMER_ART` from the absent source gives `null`.

### `TintFactorsTest`

Test: [`TintFactorsTest.java`](../src/test/java/org/wynnvets/retro/pack/generate/TintFactorsTest.java) · Subject: [`TintFactors`](../src/client/java/org/wynnvets/retro/pack/generate/TintFactors.java)

`TintFactors` is the edit a `tints` row makes: the factors it multiplies its source's channels by, and the contrast it changes after them. The suite pins the factors for each kind of tint and a strength, the contrast, a like's contrast around the named texture's tinted mean and the tint as a whole, on small hand-built images with known means.

- **`aColoursFactorIsEachChannelOver255`**:
  - `tintFactors(Colour(0xFF8000), 1, SOURCE, null, null)` equals `[1, 128/255, 0]`.
- **`matchDividesTheMatchedMeanByTheSources`**: The source takes the matched texture's colour.
  - `tintFactors(Match("minecraft:block/x"), 1, SOURCE, REFERENCE, LIVE)` equals `[0.5, 2, 0.25]`: (50, 100, 50) over (100, 50, 200).
- **`relativeToDividesWynncraftsMeanByItsReferences`**: The source changes as Wynncraft's texture changed; its own mean plays no part.
  - `tintFactors(RelativeTo("minecraft:block/x"), 1, SOURCE, REFERENCE, LIVE)` equals `[0.5, 0.25, 2]`: (25, 25, 100) over (50, 100, 50).
- **`autoDividesWynncraftsMeanByTheSources`**: The reference plays no part.
  - `tintFactors(Auto(), 1, SOURCE, REFERENCE, LIVE)` equals `[0.25, 0.5, 0.5]`: (25, 25, 100) over (100, 50, 200).
- **`strengthMovesEachFactorTowardOne`**: `factor = 1 + strength * (ratio - 1)`, from match's `[0.5, 2, 0.25]`.
  - At strength 0: `[1, 1, 1]`, none of it.
  - At strength 0.7: `[0.65, 1.7, 0.475]`.
  - `tintFactors(Colour(0xFF80FF), 0.5, SOURCE, null, null)` equals `[1, 0.5 + 64/255, 1]`: a colour too.
- **`aFactorWithNothingToMeasureIsNull`**: Each of these is null (5 assertions): `match` with no reference; `match` with a fully transparent reference; `auto` with no live image; `relative_to` with no reference; `auto` over a source whose red mean is 0 (`0xFF0080FF`), which it would divide by.
- **`aTintMultipliesBySuchFactorsClampedAndKeepsAlpha`**: `multiply` by match's factors `[0.5, 2, 0.25]` of `0xFF5A3CC8`, `0x806E28C8` and `0x00FFFFFF`.
  - `argb()` equals `[0xFF2D7832, 0x80375032, 0x0080FF40]`: 90 * 0.5 = 45, 60 * 2 = 120 and 200 * 0.25 = 50; 255 * 0.5 = 127.5 rounds to 128 and 255 * 2 stops at 255; each pixel keeps its alpha.
- **`anAutoTintOfAStripOfFramesTintsEveryFrameAlikeAndKeepsTheStrip`**: An animated texture is a strip of frames, one under another (the 2013 magma tinted to Wynncraft's molten rock). `strip` is a 1x3 strip, `0xFF643214`, `0xFF6E3C1E`, `0xFF785028` (means 110, 63.3, 30), and `live` the same strip halved, `0xFF32190A`, `0xFF371E0F`, `0xFF3C2814` (means 55, 31.7, 15).
  - `tintFactors(Auto(), 1, strip, null, live)` equals `[0.5, 0.5, 0.5]` within `1e-9`: the means run over every frame.
  - After `multiply` by them: `strip.width()` equals 1.
  - `strip.height()` equals 3: the strip, and the frame count its `.mcmeta` counts on, stay.
  - `strip.argb()` equals `live.argb()`: every frame takes the same factors.
- **`aRowWithoutATintMultipliesByOne`**: A contrast-only row keeps the source's colour and needs nothing measured.
  - `tintFactors(Unchanged(), 1, SOURCE, null, null)` equals `[1, 1, 1]`.
  - `tintFactors(Unchanged(), 0.5, SOURCE, null, null)` equals `[1, 1, 1]`: whatever the strength.
- **`aLikeHasNoFactorsOfItsOwn`**: A like takes the factors of the row it names; the generator never asks for its own.
  - `tintFactors(Like("minecraft:block/x"), 1, SOURCE, REFERENCE, LIVE)` throws `IllegalArgumentException`.
- **`contrastMovesEachVisibleChannelTowardTheMeanAndKeepsAlpha`**: `0xFF000000`, `0x80C8643C` and a transparent `0x00FFFFFF`; the two visible pixels' means are (100, 50, 30), and the transparent one counts for none.
  - After `contrast(image, 0.5)`, `argb()` equals `[0xFF32190F, 0x80964B2D, 0x00FFFFFF]`: 100 + 0.5 * (0 - 100) = 50, then 25 and 15; 100 + 0.5 * (200 - 100) = 150, then 75 and 45; each keeps its alpha, and the transparent pixel is left as it is.
  - `mean(image)` still equals `[100, 50, 30]` within `1e-9`.
- **`contrastOneKeepsTheImageZeroFlattensItAndAboveOneClamps`**: The contrast's ends.
  - `contrast(numbered(3, 2), 1)` leaves `argb()` as it was: 1 changes nothing.
  - `contrast` of `0xFF000000` and `0xFFC8643C` at 0 gives `[0xFF64321E, 0xFF64321E]`: the mean throughout.
  - The same at 3 gives `[0xFF000000, 0xFFFFC878]`: 100 + 3 * (0 - 100) = -200 stops at 0 and 400 at 255, while 200 and 120 stay.
  - `contrast(blank(2, 2), 0.5)` leaves it all zero: nothing visible, nothing to move.
- **`aTintChangesTheContrastAfterTheColourAroundTheTintedMean`**: `0xFF646464` and `0xFFC8C8C8`, red times 1.5 and half the contrast.
  - After `tint(image, [1.5, 1, 1], 0.5)`, `argb()` equals `[0xFFB07D7D, 0xFFE5AFAF]`: red becomes 150 and 255 (stopped from 300), a mean of 202.5, then 176.25 and 228.75 rounded; green and blue 125 and 175 around 150. The contrast first would give red 188 and 255.
- **`contrastAroundTheImagesOwnMeanMatchesThePlainContrast`**: With factors of 1, the plain contrast pivots on the image's own mean.
  - `tint(image, {1, 1, 1}, 0.45)` and `tint(copy, {1, 1, 1}, 0.45, <the same image's mean>)` give equal `argb()` arrays.
- **`theTintedMeanIsTheMeanAfterTheClampedMultiplyAndLeavesTheImage`**: `0xFF5A3CC8`, `0x806E28C8` and `0x00FFFFFF`, by (0.5, 5, 0.25).
  - `tintedMean(image, [0.5, 5, 0.25])` equals (50, 227.5, 50) within `1e-9`: red 45 and 55; green 300, stopped at 255, and 200; blue 50 twice; the transparent pixel counts for none.
  - `argb()` is as it was: the image is left alone.
  - `tintedMean(blank(2, 2), [1, 1, 1])` is null: nothing visible.
- **`aLikeTintChangesThePixelsItSharesAsTheNamedTextureAndTheRestAroundItsMean`**: The named texture is `0xFF646464` and `0xFFC8C8C8`; the like's image shares those two pixels and adds a black mouth, `0xFF000000`. Both take red times 1.5 and half the contrast, the named texture around its own tinted mean and the like around `pivot`, `tintedMean(named, [1.5, 1, 1])`.
  - `pivot` equals (202.5, 150, 150) within `1e-9`.
  - The named texture's `argb()` equals `[0xFFB07D7D, 0xFFE5AFAF]`, as in `aTintChangesTheContrastAfterTheColourAroundTheTintedMean`.
  - The like's `argb()` equals `[0xFFB07D7D, 0xFFE5AFAF, 0xFF654B4B]`: the shared pixels come out as the named texture's, and the mouth moves halfway to the pivot, 101.25 and 75 rounded.
  - The same three pixels tinted around their own mean, `tint(own, [1.5, 1, 1], 0.5)`, give `[0xFF8F6464, 0xFFC39696, 0xFF443232]`: the mouth pulls that mean to (135, 100, 100), so the shared pixels come out otherwise, which the like avoids.

## `org.wynnvets.retro.render`

### `IdentityMemoTest`

Test: [`IdentityMemoTest.java`](../src/test/java/org/wynnvets/retro/render/IdentityMemoTest.java) · Subject: [`IdentityMemo`](../src/client/java/org/wynnvets/retro/render/IdentityMemo.java), [`WeakIdentityMemo`](../src/client/java/org/wynnvets/retro/render/WeakIdentityMemo.java)

`IdentityMemo` and `WeakIdentityMemo` are the drawing code's caches: one value worked out from one key, kept until a different key by identity asks. The suite uses two distinct but equal strings as keys so a memo that compared by `equals` would show.

- **`aMemoWorksItsValueOutOncePerKeyByIdentity`**: An `IdentityMemo` keeps the last key's value and compares keys with `==`.
  - The same key twice makes the value once (1, 1).
  - An equal but distinct key makes it again (2), and the first key again after that makes it a third time (3): only the last is kept.
- **`aMemoRemembersANullKeyAndANullValue`**: A `null` key and a `null` value are remembered like any other.
  - `get(null, ...)` answers `made` twice from one making.
  - A key whose value is `null` is made once over two asks.
- **`aWeakMemoWorksItsValueOutOncePerKeyAndPeeksWithoutWorking`**: A `WeakIdentityMemo` keeps the last key's value, and `peek` reads it without making one.
  - `peek(KEY)` is `null` at first; after `get(KEY, ...)` it is `first`, and a second `get` returns the same instance.
  - `peek` of an equal key, and of `null`, is `null`: by identity.
  - `get(EQUAL_KEY, ...)` makes `second`, after which `peek(KEY)` is `null` again.
- **`aWeakMemoRemembersANullValueAndClears`**: A `null` value is a value, and `clear()` forgets it.
  - `get(KEY, ...)` answers `null`, and a second ask with a non-null maker still answers `null`.
  - After `clear()`, `get(KEY, ...)` makes `made`.

### `RetroAccessoriesTest`

Test: [`RetroAccessoriesTest.java`](../src/test/java/org/wynnvets/retro/render/RetroAccessoriesTest.java) · Subject: [`RetroAccessories`](../src/client/java/org/wynnvets/retro/render/RetroAccessories.java)

`RetroAccessories` draws an accessory by its level. The suite pins the pure `itemFor(accessoryTiers, gearType, level)` against the shipped rows; reading a stack's level needs Wynntils and a running client.

- **`eachLevelGetsItsTierAndEachTierStartsAtItsBelow`**: For a ring, levels 1, 19, 20, 39, 40, 59, 60, 79, 80, 99, 100 and 120 give leather, leather, gold, gold, chainmail, chainmail, iron, iron, diamond, diamond, netherite and netherite.
- **`eachAccessoryTypeHasItsOwnItem`**: At level 50, `RING`, `BRACELET` and `NECKLACE` give `vetsmod:retro/accessory/ring_chainmail`, `bracelet_chainmail` and `necklace_chainmail`.
- **`anythingElseIsNoAccessory`**: `SPEAR` and `MASTERY_TOME` give `null`.

### `RetroContainerTitlesTest`

Test: [`RetroContainerTitlesTest.java`](../src/test/java/org/wynnvets/retro/render/RetroContainerTitlesTest.java) · Subject: [`RetroContainerTitles`](../src/client/java/org/wynnvets/retro/render/RetroContainerTitles.java)

`RetroContainerTitles` decides the title retro draws on a container: the first matching `container_titles` row, else the readable title, else a `glyph_titles` row, else Wynncraft's label; blanks the player inventory's label on a container that keeps Wynncraft's and on a Wynntils full-screen view; and draws such a container on the live pack's copy of Wynncraft's own texture. The suite pins the package-private `readableTitle(Component)` and `title(rows, glyphRows, containerClass, original)` on real `Component` titles built like Wynncraft's, glyph runs in its `interface` and `space` fonts beside default-font text, `inventoryLabel(drawn, original)` and `background(drawn, texture, liveCopy)`. Drawing the labels and backgrounds needs Wynntils' events and the mixin, and is not tested; the class's static fields start out as an empty weak reference, a null decision, an empty set and a flag, so loading it builds no Minecraft or Wynntils object, and `background` reads `PackFiles.TEXTURES`, a `FileToIdConverter`, which needs no running game. `BANK_GLYPHS` is Wynncraft's account bank title, `\uDAFF\uDFF0\uE00F\uDAFF\uDF68\uF000` (a spacing character, the bank art, a spacing character, the title glyph); `inFont(text, font)` is a literal in the font `minecraft:<font>`; `rows(yaml)` parses a fixture through `ManifestFixtures.parse` and returns its `containerTitles()`.

- **`glyphRunsInOtherFontsAreDropped`**: `BANK_GLYPHS` in `interface`, a spacing character in `space`, then `Returners: Members` in the default font.
  - `readableTitle(title)` equals `"Returners: Members"`.
- **`aPlayerTradesTwoNamesKeepTheSpacesBetweenThem`**: `readableTitle` keeps the run of spaces between two words when it is four or more, and collapses the rest.
  - ` Csabi15              Wenweia ` becomes `Csabi15              Wenweia`.
  - `Item   Pedestal` (three spaces) becomes `Item Pedestal`; `A    Daily    Reward` (three words) becomes `A Daily Reward`.
- **`aTitleOfGlyphsAloneHasNothingReadable`**: Glyphs, in their own font or the default one, and punctuation alone are not readable.
  - `readableTitle(inFont(BANK_GLYPHS, "interface"))` is null.
  - `readableTitle(Component.literal(BANK_GLYPHS))` is null: private-use and unassigned characters in the default font are glyphs too.
  - `readableTitle(Component.literal(" - "))` is null.
- **`glyphsFormattingCodesAndExtraSpacesAreStrippedFromText`**: `"  \uE005 §6Daily\uDAFF\uDFF0   Rewards "` in dark gray.
  - `readableTitle(title)` equals `"Daily Rewards"`.
  - `readableTitle(Component.literal("Bank" + (char) 0x0378))` equals `"Bank"`: U+0378 is unassigned inside the BMP, which `PillCodec.isCustomGlyph` would keep; this is the case that discriminates `readable`'s missing plane bound.
- **`theFirstMatchingRowDecidesAndKeepKeepsWynncraftsLabel`**: Rows `AccountBankContainer` (`Account Bank`), `Account.*` (`Not this one`) and `Blacksmith.*` (`keep`).
  - `title(rows, "AccountBankContainer", inFont(BANK_GLYPHS, "x"))` equals `"Account Bank"`: the first matching row.
  - `title(rows, "BlacksmithSellContainer", Component.literal("Blacksmith"))` is null: `keep`, even over a readable title.
- **`withoutARowTheReadableTitleOrNothingIsDrawn`**: One row, `AccountBankContainer` (`Bank`).
  - `title(rows, "GuildMemberListContainer", "Returners: Members")` equals `"Returners: Members"`.
  - `title(rows, null, "Loot Chest")` equals `"Loot Chest"`: a screen Wynntils does not name.
  - `title(rows, null, inFont(BANK_GLYPHS, "interface"))` is null: nothing readable, so Wynncraft's label stays.
  - `title(rows, "AccountBankContainerX", "Returners: Members")` equals `"Returners: Members"`: rows match the whole class name.
- **`aTitleOfGlyphsTakesItsGlyphsRowBelowARowAndAReadableTitle`**: Rows `AccountBankContainer: Bank` and `{0xE01B: "Powder Master: Remove"}`.
  - A nameless title of a space glyph and U+E01B gives `Powder Master: Remove`.
  - `AccountBankContainer` with U+E01B gives `Bank`: its row comes first.
  - A nameless literal `Merchant` gives `Merchant`: a readable title comes first.
  - A nameless U+E006 with no row gives `null`.
- **`aGlyphCountsInTheInterfaceFontAlone`**: U+E006 gives its row in the `interface` font, and `null` in `offset/store/front`, the store's ribbon.
- **`theStoreKeepsWynncraftsLabel`**: The real rows give `null` for `StoreContainer` and `StorePageContainer`, even with a glyph that has a row.
- **`theShippedGlyphRowsNameTheirScreens`**: `glyphTitle` of the real rows: U+E006 `Merchant`, U+E01A to U+E01C the Powder Master's three screens, U+E03E `Party Finder: Join`, U+F044 and U+F048 after U+E053 `Jeweling` and `Woodworking`, U+E003 (Character Info) `null`.
- **`theInventoryLabelIsDrawnOnlyWhereRetroDrewTheContainers`**: `inventory` is `Component.literal("Inventory")`, `bank` a `Relabelled` for `AccountBankContainer` titled `Account Bank`, with no bounds, not full-screen, and `contentBook` one for `ContentBookContainer` titled `Content Book`, with no bounds, full-screen.
  - `inventoryLabel(bank, inventory)` is the same object as `inventory`.
  - `inventoryLabel(null, inventory).getString()` equals `""`: a screen that keeps Wynncraft's label keeps its art there too.
  - `inventoryLabel(contentBook, inventory).getString()` equals `""`: a full-screen view holds Wynncraft's buttons there, not the inventory.
- **`aScreenThatKeepsWynncraftsLabelIsDrawnOnTheCopyOfWynncraftsTexture`**: `chest` is `minecraft:textures/gui/container/generic_54.png`; `copies` answers `vetsmod:gui/container/wynncraft/generic_54` for `minecraft:gui/container/generic_54` and nothing for any other texture id; `bank` is the `Relabelled` of the test above.
  - `background(null, chest, copies)` equals `vetsmod:textures/gui/container/wynncraft/generic_54.png`: the copy's file.
  - `background(bank, chest, copies)` is the same object as `chest`: retro drew the label, so the vanilla chest the pack copied in stays.
  - `background(null, dispenser, copies)`, with `dispenser` = `minecraft:textures/gui/container/dispenser.png`, is the same object as `dispenser`: no copy, so the texture as it is.

### `RetroGuardTest`

Test: [`RetroGuardTest.java`](../src/test/java/org/wynnvets/retro/render/RetroGuardTest.java) · Subject: [`RetroGuard`](../src/client/java/org/wynnvets/retro/render/RetroGuard.java)

`RetroGuard` is the failure latch of the drawing code: what it guards throws nothing into the render. The suite pins, with plain code, that a stopping guard runs nothing after its first failure, a retrying one goes on, neither lets a failure out, an error included, and each answers its fallback for a failure. What it logs is not checked.

- **`aStoppingGuardRunsNothingAfterItsFirstFailure`**: A stopping guard runs its body until one fails, then nothing more.
  - A first run increments the counter to 1 and `stopped()` is false.
  - After a run that throws, `stopped()` is true; a further run leaves the counter at 1.
  - `call(() -> "body", "fallback")` then answers `fallback`.
- **`aRetryingGuardGoesOnAfterAFailure`**: A retrying guard swallows each failure and goes on.
  - After two failing runs `stopped()` is false.
  - A third run executes (the counter is 1) and `call(() -> "body", "fallback")` answers `body`.
- **`aFailingCallAnswersItsFallback`**: A `call` whose body throws answers its fallback.
  - `call(() -> { throw ...; }, "fallback")` equals `fallback`.
- **`aLinkageErrorIsCaughtAsAMissingWynntilsClassThrowsIt`**: A `NoClassDefFoundError` is caught like an exception.
  - After a run that throws `NoClassDefFoundError("com/wynntils/Missing")`, a stopping guard's `stopped()` is true.
- **`anErrorIsCaughtAsAnExceptionIs`**: Picking a stack's model has no event bus above it to catch what escapes.
  - A run that throws `StackOverflowError` returns; a `call` that throws `AssertionError` answers `fallback`.
- **`aCallEvenIfStoppedStillRunsAndItsFailureCounts`**: `callEvenIfStopped` is for what decides how to draw once a guard has stopped.
  - A failing one answers `fallback` and stops the guard.
  - It then still answers `body`, while a plain `call` answers `fallback`.
- **`aBodyMayAnswerNull`**: A body that returns `null` is not a failure.
  - `call(() -> null, "fallback")` equals `null`.

### `RetroHeartFlashTest`

Test: [`RetroHeartFlashTest.java`](../src/test/java/org/wynnvets/retro/render/RetroHeartFlashTest.java) · Subject: [`RetroHeartFlash`](../src/client/java/org/wynnvets/retro/render/RetroHeartFlash.java)

`RetroHeartFlash` decides when `RetroHud`'s hearts flash, by vanilla's rules on a row's halves. The suite pins the timing on plain numbers, starting from health 1000 filling 20 halves at tick 100 unless it says otherwise.

- **`theFirstFrameDoesNotFlash`**: No tick up to +30 flashes after the first `update`.
- **`aFallFlashesForASecondEveryThreeTicks`**: After 900 health at 18 halves, ticks +3 to +5, +9 to +11 and +15 to +17 flash and no others up to +30.
- **`aRiseDoesNotFlash`**: From 500 at 10 halves to 600 at 12, no tick up to +30 flashes, unlike vanilla.
- **`healthThatLeavesTheRowAloneDoesNotFlash`**: Overhealth rising to 1500 and falling to 1100, all at 20 halves, never flashes.
- **`aRowMovedByItsMaximumAloneDoesNotFlash`**: Health staying 1000 while the row goes to 10 halves and back never flashes.
- **`theRowFromBeforeAChangeIsKeptForASecondAfterTheLastOne`**: After changes at 500 ms and 1400 ms, `shownHalves()` stays 20 through 2400 ms, exactly a second after the last, and is 12 at 2401 ms.
- **`aResetForgetsTheRowAndAnyFlash`**: A `reset` mid-flash stops it, and the next `update` starts afresh at its own row, unflashing, even though it is lower.

### `RetroHudGlyphsTest`

Test: [`RetroHudGlyphsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroHudGlyphsTest.java) · Subject: [`RetroHudGlyphs`](../src/client/java/org/wynnvets/retro/render/RetroHudGlyphs.java)

`RetroHudGlyphs` finds Wynncraft's HUD in the action bar's text, for the segment matchers. The suite pins `findLevel(actionBar, inFont)`, `findNumber(actionBar, inFont, health)` and `numberGlyphs(segmentText)` on plain strings; `indicesIn` reads a Wynntils `StyledText`, and is not tested.

- **`eachNumberIsFoundInItsOwnSpacers`**: Health's number, a character, then mana's.
  - `findNumber(bar, all, true).group()` equals health's number.
  - `findNumber(bar, all, false)`: `group()` equals mana's number, `start()` is health's length plus 1, and `end()` the bar's length.
- **`mountEnergyBeforeTheManaNumberIsPassedOver`**: The energy glyph Wynntils' mana matcher gives up on, right before the number. `group()` equals mana's number.
- **`aDecimalNumberIsFoundThoughWynntilsCannotParseIt`**: A value with a decimal point and a `k`. `group()` equals the whole run.
- **`nothingElseIsTakenForANumber`**: `findNumber` is empty for the energy glyph alone (no slash), for mana's number sought as health's and health's as mana's, for one in no index of the font, for glyphs with no spacers, and for an empty string.
- **`aNumbersGlyphsLoseOnlyTheOuterSpacers`**: `numberGlyphs(mana's number)` equals its glyphs with the spacers between them.
- **`theLevelIsFoundInItsSpacers`**: Level 120 with a character on either side.
  - `group()` equals the level with its spacers; `start()` is 1 and `end()` is 1 plus its length.
- **`highMountEnergyBeforeTheLevelIsPassedOver`**: The energy glyph at the digit 0's code point, in its own spacers, right before the level.
  - `group()` equals the level, and `start()` the energy glyph's length.
- **`aRunInAnotherFontBeforeTheLevelIsPassedOver`**: A run in spacers just like the level's, right before it, with only the level's indices in the level's font.
  - `group()` equals the level, and `start()` the other run's length.
- **`theSpacerClosingARunInAnotherFontMayOpenTheLevel`**: Two digits sharing the one spacer between them, the first out of the level's font.
  - `group()` equals the second digit with the shared spacer and the closing one.
- **`nothingElseIsTakenForTheLevel`**: `findLevel` is empty for the energy glyph alone, for digits with no spacers, for an empty string, for the level with no index in the level's font, and for a separator followed by a digit, where taking the separator for the closing spacer would leave a digit behind.

### `RetroHudReadingsTest`

Test: [`RetroHudReadingsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroHudReadingsTest.java) · Subject: [`RetroHudReadings`](../src/client/java/org/wynnvets/retro/render/RetroHudReadings.java)

`RetroHudReadings` keeps what `RetroActionBar` last read from the action bar for its armour and bubble rows and the numbers. The suite pins what each bar means for them on plain values, with a bar heard at time 0 unless a test says otherwise.

- **`nothingIsDrawnBeforeABarIsRead`**:
  - `armourHalves(0)` and `bubbles(0)` equal `NO_ROW`.
  - `healthNumber(0)` and `manaNumber(0)` are `null`.
- **`aFullMeterDrawsNoArmourRow`**:
  - After a 25/25 meter, `armourHalves(0)` equals `NO_ROW`.
  - After the ultimate rim's 32/32, it equals `NO_ROW` too.
- **`aMeterBelowFullDrawsItsShareOfTheRow`**:
  - After 24/25, `armourHalves(0)` equals 19: a step lost takes a half.
  - After 1/25, it equals 1: never empty while anything is left.
- **`anEmptyMeterDrawsAnEmptyRow`**: After 0/0, Wynncraft's empty rim, `armourHalves(0)` equals 0, not `NO_ROW`.
- **`theMeterHoldsThroughItsAnimationButNotOtherwise`**: From 24/25.
  - After an animation frame, `armourHalves(0)` equals 19.
  - After a bar with neither meter nor animation, it equals `NO_ROW`.
- **`aRimWithAValueBeatsTheEmptyGlyphBesideIt`**: `shownMeter`, for a bar holding both badges' rims.
  - `[0/0, 20/32]` gives 20/32, and `[32/32, 0/0]` gives 32/32: the empty glyph loses in either order.
  - `[25/25, 20/32]` gives 20/32: otherwise the emptiest.
  - `[0/0]` gives 0/0, and an empty list `null`.
- **`chargeFillsBubblesRoundedDownButAtLeastOne`**: Out of 22, `bubbles(0)` equals 0 at frame 0, 1 at frame 1, 5 at frame 11 and 9 at frame 21, which is not yet ready.
- **`onlyAReadyUltimateFillsTheRowEvenOverItsLastFrame`**: After a ready bar that also has frame 21, `bubbles(0)` equals `BUBBLES`.
- **`aChargeWithNoMaximumDrawsNoBubbles`**: After 0/0, Wynntils' empty `UltimateInfo`, `bubbles(0)` equals `NO_ROW`.
- **`aChargeThatCannotBeReadEmptiesARowThatWasReady`**: After a ready bar then a 0/0 charge, what `RetroActionBar` passes when it cannot read one, `bubbles(0)` equals `NO_ROW`, not ten through a recharge.
- **`theLevelTakesTheBubblesAwayAndOtherFramesHoldThem`**: From frame 11.
  - After a bar with neither charge nor level, `bubbles(0)` equals 5.
  - After a bar with the level, it equals `NO_ROW`.
- **`aBarWithoutANumberTakesItAway`**:
  - After a bar with both, `healthNumber(0)` equals `"health"` and `manaNumber(0)` `"mana"`.
  - After a bar with only mana's, `healthNumber(0)` is `null` and `manaNumber(0)` still `"mana"`.
- **`clearForgetsEverythingUntilABarIsHeardAgain`**: After `clear` and a new `heard(0)`, `armourHalves(0)` and `bubbles(0)` equal `NO_ROW`, and `healthNumber(0)` and `manaNumber(0)` are `null`.
- **`readingsDropOutOnceNoBarHasArrivedForABarsLife`**:
  - At `BAR_LIFE_MILLIS`, `armourHalves` equals 19, `bubbles` 5, `healthNumber` `"h"` and `manaNumber` `"m"`.
  - A millisecond later, both rows equal `NO_ROW` and both numbers are `null`.
  - After `heard` at that time, with no new `update`, `armourHalves` equals 19.

### `RetroHudTest`

Test: [`RetroHudTest.java`](../src/test/java/org/wynnvets/retro/render/RetroHudTest.java) · Subject: [`RetroHud`](../src/client/java/org/wynnvets/retro/render/RetroHud.java)

`RetroHud` draws vanilla's hearts, food, armour, air, experience bar and level number from Wynntils' health, mana and combat experience and from the action bar while the retro pack is live on Wynncraft. The suite pins its maths on plain numbers, through the package-private `halves(current, max)` (the halves of a row of ten hearts or shanks a value fills, out of `HALVES`, 20), `fill(icon, halves)` (whether one icon is `Fill.EMPTY`, `HALF` or `FULL`) and `progressWidth(current, max)` (the experience bar's fill in pixels). Drawing, `RetroActionBar`, the segment matchers and the mode need a running client and Wynntils' models, and are not tested; the class's static fields are sprite `Identifier`s, plain holders (`RetroHeartFlash`, `RetroHudReadings`) and a guard, so loading it builds no Wynntils object.

- **`onlyABarFromSinceTheLastWorldCounts`**: `isCurrentBar(bar, stale)` is false for no bar and for the bar a disconnect left behind, and true for a new bar, with or without one left behind.
- **`aFullValueFillsTheRowAndNothingLeftFillsNone`**:
  - `halves(100, 100)` and `halves(150, 100)` equal `HALVES`: at or above the maximum.
  - `halves(0, 100)`, `halves(-5, 100)` and `halves(5, 0)` equal 0: nothing left, or no maximum.
- **`anyLossShowsAndAnythingLeftShowsAHalf`**: Unlike vanilla, which rounds its points up, a row rounds down, but never to nothing while anything is left.
  - `halves(99, 100)` and `halves(999_999, 1_000_000)` equal 19.
  - `halves(1, 1_000)` and `halves(9, 100)` equal 1.
- **`inBetweenARowFillsTheHalvesTheValueCoversInFull`**:
  - `halves(50, 100)` and `halves(54, 100)` equal 10; `halves(55, 100)` equals 11.
  - `halves(2_000_000_000, 2_100_000_000)` equals 19: the product does not overflow.
- **`overhealthFillsARowPerMaximumAndAnyOfItShows`**: `overhealthHalves` counts through the colours.
  - It is 0 at or below the maximum and with no maximum.
  - Over a maximum of 200: 300 gives 10, 400 gives 20, 500 gives 30, 800 gives 60, and 5000 stays 60.
  - `overhealthHalves(17_959, 17_815)` is 1: any of it takes a half. `overhealthHalves(Integer.MAX_VALUE, 1)` is 60: no overflow.
- **`eachOverhealthColourFillsOverTheOneBeforeIt`**: `overhealthColourHalves`.
  - With 10 halves: orange 10, yellow 0.
  - With 30: orange 20, yellow 10, green 0.
  - With 60: yellow 20, green 20.
- **`iconsFillFromTheFirstAsVanillasHeartsDo`**:
  - For each icon 0-9: `fill(icon, HALVES)` is `FULL` and `fill(icon, 0)` is `EMPTY`.
  - With 7 halves: icon 2 is `FULL`, icon 3 `HALF`, icon 4 `EMPTY`.
  - `fill(0, 1)` is `HALF`; `fill(1, 2)` is `EMPTY`.
- **`theExperienceFillIsVanillasProgressTimes183WithinTheBar`**:
  - `progressWidth(1, 2)` equals 91, `progressWidth(99, 100)` 181 and `progressWidth(1, 183)` 1.
  - `progressWidth(1, 184)` equals 0: cut to whole pixels.
  - `progressWidth(1, 1)` and `progressWidth(Integer.MAX_VALUE - 1, Integer.MAX_VALUE)` equal 182: never wider than the bar.
- **`noProgressOrNoLevelDrawsNoFill`**:
  - `progressWidth(0, 100)`, `progressWidth(-1, 100)` and `progressWidth(5, 0)` equal 0.

### `RetroInventoryEffectsTest`

Test: [`RetroInventoryEffectsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroInventoryEffectsTest.java) · Subject: [`RetroInventoryEffects`](../src/client/java/org/wynnvets/retro/render/RetroInventoryEffects.java)

`RetroInventoryEffects.isHidden` tests an effect against the shipped `hidden_inventory_effects`: Wynncraft's endless attack-speed effects are left out of the inventory's effect list, and nothing else is. Filtering a live effect list needs a running client and is not tested.

- **`theEndlessAttackSpeedEffectsAreHidden`**:
  - `isHidden("minecraft:haste", true)` is true.
  - `isHidden("minecraft:mining_fatigue", true)` is true.
- **`anEffectThatRunsOutStillShows`**:
  - `isHidden("minecraft:haste", false)` is false.
  - `isHidden("minecraft:mining_fatigue", false)` is false.
- **`otherEffectsStillShowEvenWhenEndless`**:
  - `isHidden("minecraft:speed", true)` is false.
  - `isHidden("minecraft:night_vision", true)` is false.
  - `isHidden("minecraft:haste_extra", true)` is false: the patterns match whole ids.

### `RetroSlotIconsTest`

Test: [`RetroSlotIconsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroSlotIconsTest.java) · Subject: [`RetroSlotIcons`](../src/client/java/org/wynnvets/retro/render/RetroSlotIcons.java)

`RetroSlotIcons` draws a gear box's or a tome's type, and the Ability Tree's glint, over a slot's item. The suite pins its pure parts: where the icon sits on a slot, how big it is drawn, which item the shipped `gear_box_icons` rows draw for a gear type, and on which screen the Ability Tree button glints. Drawing needs Wynntils' item model and a running client and is not tested.

- **`anIconIsCentredOnTheSlot`**: A 12-pixel icon leaves 2 pixels of the 16-pixel slot on each side.
  - `iconOffset(0.75f)` equals `2f`.
- **`anOutlinedIconsTextureIsGrownSoItsArtStaysItsRowsSize`**:
  - `drawnScale` of a row of outline 3 and scale 0.375 equals `0.515625f`, three pixels of outline each side growing the texture from 16 to 22, and its offset equals `3.875f`.
  - `drawnScale` with no outline equals the row's scale.
- **`aTypeIsDrawnAtItsOutlinedRowsScaleOrElseItsGearBoxRowsScale`**: A type with a shipped `outlined_icons` row is drawn at that row's scale, grown by its outline; failing that, at its `gear_box_icons` group's scale.
  - `iconScale(stacks, "SPEAR")` equals `0.703125f`: 0.625 * 18 / 16, one pixel of outline each side.
  - `iconScale(stacks, "ARMOUR_TOME")` equals `0.7734375f`: 0.6875 * 18 / 16, one pixel each side; the tomes' art is the Allegiance shield's size.
  - `iconScale(stacks, "HELMET")` equals `0.75f`.
  - `iconScale(stacks, "GUILD_TOME")` equals `0.6875f`: the Allegiance tome's shield is a `gear_box_icons` item a little under an armour piece's size.
  - `iconScale(stacks, "MASTERY_TOME")` equals `0f`: a type with no row draws nothing.
- **`theAbilityTreesGlintIsOnlyOnAScreenRetroRelabelled`**: The Ability Tree button glints on a relabelled screen, and not on the tree screen's Ability Points button, which is the same Wynntils item.
  - `abilityTreeOverlay(true)` is `SlotOverlay.GLINT`.
  - `abilityTreeOverlay(false)` is `SlotOverlay.NONE`.
- **`eachGearTypeWithARowGetsItsItemAndATypeWithNoRowNone`**:
  - `itemFor("BOOTS")`, `itemFor("RING")` and `itemFor("GUILD_TOME")` equal `minecraft:iron_boots`, `minecraft:gold_nugget` and `minecraft:shield`.
  - `itemFor("MASTERY_TOME")` is null: not a gear box.
  - `itemFor("SPEAR")` is null: an outlined icon.
  - `itemFor("spear")` is null: the enum's own name.

### `RetroSlotValuesTest`

Test: [`RetroSlotValuesTest.java`](../src/test/java/org/wynnvets/retro/render/RetroSlotValuesTest.java) · Subject: [`RetroSlotValues`](../src/client/java/org/wynnvets/retro/render/RetroSlotValues.java)

`RetroSlotValues` reads a value from a button's lore and draws it in the button's slot. The suite pins the row logic: which `slot_values` row an item on a container has (`valueRow`) and what it reads from the lore (`value`). Drawing the value needs a running client and is not tested.

- **`aSlotValueComesFromTheNamedItemsLore`**: The Trade Market's amount, from the real `slot_values` row.
  - `valueRow(rows, "TradeMarket(Buy|Sell|Order)Container", "Set Amount")` is present.
  - `valueRow` is `null` for `Set Price` on the Buy view, and for `Set Amount` on `AccountBankContainer`.
  - `value(row, <the Set Amount dump's six lore lines>)` equals `20`: the lore keeps Wynncraft's section signs, and the pattern is found inside the line.
  - `value(row, ["\u00A72Current: 1,024"])` equals `1,024`.
  - `value` is `null` for lore with no such line, and for no lore.

### `RetroSlotsTest`

Test: [`RetroSlotsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroSlotsTest.java) · Subject: [`RetroSlots`](../src/client/java/org/wynnvets/retro/render/RetroSlots.java)

`RetroSlots` marks the slots `slot_fills` picks, glazes them with glass of the colour of the row that picked them (`clear`, or white or another of Minecraft's 16 dye colours) and makes some inert. A row marked `open` leaves its slots answering the mouse while they are empty. The suite pins its row logic on plain numbers: which container rows apply to a container (`applies`), which slots of a chest (nine columns, counted across then down) they pick (`covers`, `containerSlots`), whatever those hold or only while empty, which they leave out and in which glass; how a Wynntils full-screen view takes only the rows naming its class, whose `slots` past the chest pick the part below; what the shipped rows pick, and in which glass, on the banks, the Trade Market's views, the blacksmith and identifier, Character Info, the content book, the Powder Master, the merchant, the Party Finder, the mastery tomes, the scavenger's merchant and tinker, the Mount Feeder and every other screen; which inventory slots the shipped `image_edits` paint over (`paintedOver`); and how a screen's picked slots divide into glass, accessories and inert slots (`panelsOf`). Reading the screen, the player's slots (which come from Wynntils), whether a slot holds an item and the painting need a running client and are not tested.

- **`fills`**: Helper: the `slot_fills` rows of a manifest parsed from the given YAML.
- **`row`**: Helper: the first row of `fills` for one YAML row, as a `ContainerSlots`.
- **`slots`**: Helper: the keys of `containerSlots(fills, containerClass, title, size, bounds, false)`, the slots the rows glaze whatever their glass.
- **`glazed`**: Helper: a map of the given slots, each to a `Pane` of one colour that is not `open`.
- **`range`**: Helper: the slots from one to another, both included.
- **`aRowPicksItsRowsColumnsAndSlots`**: `{container: 'A', rows: [5], cols: [0], slots: [12]}`, with no bounds.
  - `covers(row, 45, null)` is true: row 5 starts at 45.
  - `covers(row, 53, null)` is true: and ends at 53.
  - `covers(row, 44, null)` is false: 44 is row 4, column 8.
  - `covers(row, 9, null)` is true: column 0.
  - `covers(row, 12, null)` is true.
  - `covers(row, 13, null)` is false.
- **`allPicksEverySlotAndExceptLeavesSlotsOut`**: `sell` is `{container: 'A', slots: all, except: [22, '28-29']}` and `buttons` is `{container: 'A', rows: [5], except: [49]}`.
  - `covers(sell, 0, null)` and `covers(sell, 53, null)` are true.
  - `covers(sell, 22, null)` is false: the slot the player fills.
  - `covers(sell, 29, null)` is false: a range.
  - `covers(buttons, 45, null)` is true.
  - `covers(buttons, 49, null)` is false: `except` beats the row's own rows.
  - `covers(buttons, 44, null)` is false: a row without `all`.
- **`outsideBoundsPicksEverySlotWynntilsLeavesOutAndNothingWithoutBounds`**: `{container: 'A', slots: outside_bounds}`.
  - `covers(row, 44, BANK_BOUNDS)` is false.
  - `covers(row, 45, BANK_BOUNDS)` is true.
  - `covers(row, 53, BANK_BOUNDS)` is true.
  - `covers(row, 53, null)` is false: no bounds, nothing outside them.
- **`aRowAppliesByWholeClassNameOrByTitle`**: A bank row by class and a rewards row by title.
  - `applies(bank, "AccountBankContainer", "Account Bank")` is true.
  - `applies(bank, "CharacterBankContainer", "Character Bank")` is true.
  - `applies(bank, "GuildBankContainer", "Account Bank")` is false.
  - `applies(bank, null, "Account Bank")` is false: Wynntils does not name it.
  - `applies(rewards, null, "Daily Rewards")` is true.
  - `applies(rewards, "DailyRewardContainer", "Daily Rewards")` is true.
  - `applies(rewards, null, "Rewards")` is false.
- **`unlessSkipsAContainerByClassOrByTitle`**: `{title: '.*', slots: all, unless: 'GuildBankContainer|Powder Master.*'}`.
  - `applies` is true for `GuildMemberListContainer` and for a nameless `Merchant`.
  - `applies` is false for `GuildBankContainer` and for a nameless `Powder Master: Remove`.
- **`aFallbackRowAppliesOnlyWhereNoEarlierRowDid`**: A `fallback: true` row picks slots only on a container no earlier container row applied to.
  - With rows `BankContainer` slot 0, title `Merchant` slot 1, a fallback `.*` slot 8 `unless` `ChestContainer`, and title `Merchant` slot 2: the bank gets `{0}`.
  - The merchant gets `{1, 2}`: a row after the fallback still counts.
  - `OtherContainer` gets `{8}`: the player row does not count as applying.
  - `ChestContainer` gets `{}`: the fallback's own `unless` still skips.
- **`theFallbackRowLeavesEveryScreenWithARowOfItsOwnToThatRow`**: With the shipped rows, no screen with a row of its own, and none whose empty slots take the player's things, is glazed in every slot.
  - For thirty container classes (the banks, the guild bank, bookshelf, misc bucket, pouches, identifier and its augments, blacksmith, crafting station, scrap menu, Mount Feeder, the Trade Market's market, order, filters, trades and reveal views, Character Info, and the loot chest, flying chest, reward and event containers), `slots(..., "Title", 54, BANK_BOUNDS)` is not all of `0-53`. The Trade Market's buy and sell views are left out: their own rows glaze every slot, so a fallback would not show there.
  - For the titles `Merchant`, `Item Pedestal`, `Housing Islands`, `Available Islands`, `Powder Master: Infuse`, `Party Finder: Join` and a player trade's, `slots(..., 54, null)` is not all of `0-53` either.
- **`aBlankNameIsAFillerAndAnyOtherIsAnItem`**:
  - `blankName` is true for an empty name, a space, formatting codes round a space, `À` (Wynncraft's space) and glyphs.
  - `blankName` is false for `Skill Crystal`, with or without a colour, and for `À` before `Page 2`.
- **`containerSlotsJoinTheRowsThatApplyWithinTheContainer`**: Rows parsed in the test: the player row, `{container: 'TradeMarketContainer', rows: [5]}`, `{container: '(Account|Character)BankContainer', slots: outside_bounds}`, `{container: 'GuildMemberListContainer', cols: [0, 1]}` and `{title: 'Account Bank', slots: [0]}`.
  - `slots(fills, "TradeMarketContainer", "Trade Market", 54, null)` equals slots 45-53.
  - `slots(fills, "AccountBankContainer", "Account Bank", 54, BANK_BOUNDS)` equals slots 45-53 and 0: the class row and the title row together.
  - `slots(fills, "GuildMemberListContainer", "Returners: Members", 45, null)` equals columns 0 and 1 of rows 0-4: a five-row chest has no slot 45.
  - `slots(fills, null, "Loot Chest", 27, null)` is empty.
- **`whereTwoRowsPickASlotTheFirstOnesGlassShows`**: Rows `{container: 'A', slots: [0], glass: lime}`, `{container: 'A', rows: [0], glass: gray}` and `{container: 'A', slots: all}`, over 18 slots with no bounds.
  - `containerSlots(fills, "A", "Title", 18, null, false)` equals slot 0 as `Pane("lime", false)`, slots 1-8 as gray and slots 9-17 as white, the glass a row names nothing getting white.
- **`theBanksButtonsAreWhiteBetweenTwoGreyEnds`**: The shipped rows. Wynntils' `PersonalStorageContainer` has the storage type at 47 and the pages at 51 and 52.
  - For each of `AccountBankContainer`, `CharacterBankContainer`, `PersonalBlockBankContainer`, `IslandBlockBankContainer`, `BookshelfContainer` and `MiscBucketContainer`, 54 slots, `BANK_BOUNDS`: `containerSlots` equals slots 46-52 on white glass and slots 45 and 53 on gray.
- **`theTradeMarketsViewsAreGreyWithWhiteButtonsAndTheItemTradedLime`**: The shipped rows. By Wynntils' `TradeMarketModel`, the item on sale is at 22 (its sellable slot, an "Empty Item Slot" placeholder until one is picked), the price at 28 (`TM_SELL_PRICE_SLOT`) and, by `TradeMarketBulkSellFeature`'s `AMOUNT_ITEM_SLOT`, the quantity at 31, each always holding a named item, so they answer the mouse on their glass; the buy view's art puts its item, price and quantity in the same places.
  - For each of `TradeMarketSellContainer` and `TradeMarketBuyContainer`, 54 slots, bounds `{22}`: `containerSlots` equals slots 0-53 on gray, with slots 28, 30, 31, 32, 34 and 46-52 on white and slot 22 on lime.
  - `TradeMarketOrderContainer`, `Trade Market: Order`, 54 slots, no bounds: slots 0-53 on gray but 21-25 and 30-34, which stay slots, with slots 46-52 on white and slot 28 on lime.
  - `TradeMarketFiltersContainer`, `Trade Market: Filters`: slots 3, 39, 45 and 53 on gray, and slots 12, 21, 30 and 46-52 on white: a divider down the fourth column, the rest being slots.
  - `TradeMarketTradesContainer`, `Trade Market: Trades`: slots 0-8, 36-45, 9, 17, 18, 26, 27, 35 and 53 on gray, a frame round the three shelves, and slots 46-52 on white.
- **`theBlacksmithAndTheIdentifierAreGreyRoundTheBenchWithWhiteButtons`**: The shipped rows. Wynntils' bounds are rows 1 and 2, columns 2 to 6 (slots 11-15 and 20-24) for the sell screen and the identifier, row 1 alone (11-15) for Repair, and 11 alone for the augments view.
  - For each of `BlacksmithSellContainer` and `ItemIdentifierContainer`, 27 slots, with the bench as bounds: `containerSlots` equals slots 0-26 but the bench on gray, with slots 17 and 18 on white.
  - `BlacksmithRepairContainer`, bounds 11-15: slots 0-26 but 11-15 on gray, with slot 18 on white.
  - `ItemIdentifierAugmentsContainer`, bounds `{11}`: slots 0-26 but 11, 13, 14 and 15 on gray, with slots 17 and 18 on white: 13 to 15 stay slots too.
- **`characterInfosButtonsAreWhiteRoundClearAndGreyWithTheSkillBooksSlots`**: The shipped rows. `CharacterInfoContainer`, `Character Info`, 27 slots, no bounds.
  - `containerSlots` equals slots 0, 1, 10, 18 and 19 on gray, 7, 8, 9, 16, 17, 25 and 26 on white, and 2-6 and 20-24 on clear glass that is not `open`; the skill books, 11-15, stay slots.
- **`aFullScreenViewTakesOnlyRowsNamingItsClassAndTheirSlotsReachThePartBelow`**: Rows: the player row, `{title: 'Book', slots: [0]}`, `{container: 'BookContainer', slots: [1, 9, '30-31', 45], except: [31]}` and a fallback `{title: '.*', slots: all}`; the container has 9 slots.
  - With `fullScreen` true, `containerSlots(fills, "BookContainer", "Book", 9, null, true)` equals slots 1, 9 and 30 on white: no title row and not the fallback; 9 and 30 are below its nine, `except` leaves out 31 and 45 is past the hotbar.
  - With `fullScreen` false it equals slots 0 and 1 on white: elsewhere a row picks the chest's slots alone.
- **`theContentBooksEntriesStaySlotsAndWynncraftsButtonsBelowThemAreGlass`**: The shipped rows. On a Wynntils full-screen view, Wynncraft fills the part below the chest with its buttons, the scroll buttons being menu slots 65 and 69.
  - `containerSlots(fills, "ContentBookContainer", "Content Book", 54, range(0, 53), true)` equals menu slots 54-89 on gray, with slots 58, 65, 66, 67, 68 and 69 on white.
- **`thePowderMastersItemSlotIsClearAndOpenItsPowdersPlainAndItsButtonsWhite`**: The shipped rows, for `Powder Master: Infuse`, `Remove` and `Upgrade`, 27 slots, no class.
  - Each view equals slots 0-26 on gray less the slots left plain (`Infuse` 12-15, `Remove` none, `Upgrade` 11-14), with slots 0, 9, 17 and 18 on white.
  - The item's slot is `Pane("clear", true)`: slot 11 on `Infuse`, 13 on `Remove` and 15 on `Upgrade`.
- **`theMerchantsFrameIsGreyWithOneWhiteButtonAndTheWaresSlots`**: The shipped rows. `Merchant`, 54 slots, no class.
  - `containerSlots` equals slots 0-8 and the columns 0 and 8 of rows 1-5 on gray, with slot 4 on white.
- **`eachPartyFinderViewIsFramedInGreyOverARowOfWhiteButtons`**: The shipped rows. For each of `Party Finder: Create`, `Join`, `Queue` and `Search`, 54 slots, no class.
  - `containerSlots` equals slots 0-8, 36-44, 9, 17, 18, 26, 27 and 35 on gray, with slots 45-53 on white.
- **`theMasteryTomesAreGreyBarTheTomesRingOfSlotsAndTheBackButton`**: The shipped rows. `MasteryTomesContainer`, `Mastery Tomes`, 54 slots.
  - `containerSlots` equals slots 0-53 but 4, 11, 15, 19, 22, 25, 28, 30, 31, 32, 34, 38, 42 and 49 on gray, with slot 45, the back button, on white.
- **`theScavengersMerchantHasARowOfWhiteButtonsUnderItsWares`**: The shipped rows. `Scavenger: Merchant`, 54 slots, no class.
  - `containerSlots` equals slots 45-53 on white.
- **`theScavengersTinkerIsWhiteBetweenGreyEdgesOverAClearOpenItemSlot`**: The shipped rows. `Scavenger: Tinker`, 54 slots, no class.
  - `containerSlots` equals slots 0-44 on white, columns 0 and 8 of rows 0-5 on gray, slot 51 on gray and slot 52 as `Pane("clear", true)`; slots 46-50 stay slots.
- **`theItemUpgraderIsGreyWithItsTablesSevenMarksWhite`**: The shipped rows. `Item Upgrader`, 27 slots, no class.
  - `containerSlots` equals slots 0-26 on gray but 10, 12, 14, 16, 20, 22 and 24 on white, the seven marks on the art's table.
- **`ascensionsItemSlotIsClearAndOpenItsGemPinkAndItsButtonsWhite`**: The shipped rows. `Item Upgrader: Ascension`, 27 slots, no class.
  - `containerSlots` equals slots 0-26 on gray but 12-15 and 21-23, which stay slots; 2-6, 17 and 18 on white; slot 11 as `Pane("clear", true)`; and slot 24 on pink.
- **`pouchesItemSlotIsClearAndOpenAndItsButtonsWhite`**: The shipped rows. `Item Upgrader: Pouches`, 27 slots, no class.
  - `containerSlots` equals slots 0-26 on gray but 12-15 and 21-24, which stay slots; 17 and 18 on white; and slot 11 as `Pane("clear", true)`.
- **`thePowderViewsAreGreyWithTheirButtonsWhiteAndUpgradesItemSlotClearAndOpen`**: The shipped rows. `Item Upgrader: Powder Upgrade` and `Item Upgrader: Powder Remove`, 27 slots each, no class.
  - Powder Upgrade: slots 0-26 on gray but 11-14, which stay slots; 17 and 18 on white; slot 15 as `Pane("clear", true)`.
  - Powder Remove: slots 0-26 on gray but 13, which stays a slot; 17 and 18 on white.
- **`theHousingMasterIsGreyWithItsSevenButtonsWhite`**: The shipped rows. `Housing Master`, a title in plain text, 27 slots, no class.
  - `containerSlots` equals slots 0-26 on gray but 10-14, 16 and 21 on white; the fallback glazed it white before.
- **`aHousingBlockListHasGreyEdgesWithWhiteArrowsAndItsBlocksOnSlots`**: The shipped rows. `Decoration Type Blocks` and `Wood Type Blocks`, titles in plain text, 54 slots, no class.
  - For each, `containerSlots` equals columns 0 and 8 on gray but 0 and 8, the page arrows, on white; columns 1-7 stay slots.
- **`mountSettingsIsGreyWithItsPanelsThreeMarksWhite`**: The shipped rows. `Mount Settings`, 27 slots, no class.
  - `containerSlots` equals slots 0-26 on gray but 11, 13 and 15 on white, the three marks on the art's panel.
- **`theMountFeedersDividerIsGrey`**: The shipped rows. `MountFeederContainer`, `Mount Feeder`, 54 slots.
  - `containerSlots` equals slots 1, 10, 19, 28, 37 and 46 on gray.
- **`everyOtherScreenClosesEveryEmptySlotInWhite`**: The shipped rows.
  - `GuildMemberListContainer`, `Returners: Members`, 54 slots: `containerSlots` equals slots 0-53 on white.
- **`eachScreenWithWaresOrAChoiceGlazesOnlyItsButtons`**: The shipped rows, on the screens no test of their own pins.
  - `slots(...)` of `TradeMarketContainer`, 54 slots: slots 45-53, the row under the listings.
  - `TradeMarketRevealItemsContainer`, 9 slots: slot 8, the checkmark.
  - A nameless `Item Pedestal`, 9 slots: `containerSlots` gives 0, 1, 2, 4, 6, 7 and 8 on gray and its sign (5) on white; its item (3) stays a slot.
  - A nameless `Housing Islands`, 27 slots: `containerSlots` gives the frame (0-8, 18-26, 9 and 17) on gray round the middle row's seven (10-16) on white. A nameless `Available Islands`, 45 slots: 1, 9, 18 and 37 on gray and 0, 10, 19, 27, 28 and 36 on white, the two left columns; the islands are slots.
  - `GuildBankContainer`, 45 slots: columns 0 and 1 of rows 0-4, its buttons; the rest is storage.
  - `GuildManagementContainer`, 27 slots: `{0, 1, 7, 8, 9, 10, 16, 17, 18, 19, 25, 26}`, the two columns each side; the middle's buttons are on plain slots.
  - `MountFeederContainer`, 45 slots: `{1, 10, 19, 28, 37}`, the column between the mount's slots and the food's.
  - `containerSlots` of `CraftingStationContainer`, `Jeweling`, 27 slots (three rows: Wynntils' bounds, rows 0 to 6, are its 27 and the inventory's 36): slots 1, 4, 18, 19 and 22 on gray, with slots 10 and 13 on white, 13 being the checkmark.
- **`aPlayerTradeIsGlassOnlyOnItsCentreColumnAndCheckmarks`**: The shipped rows, with the title through `readableTitle`, so its rule and the row's pattern cannot drift apart. `containerSlots` of a 27-slot container titled with two names 4 or 14 spaces apart equals slots 4, 13 and 22 (the centre column) on gray and 5 and 21 (the checkmarks) on white; 3 spaces apart its `slots` are 0-26, through the fallback.
- **`theScreensThatTakeThePlayersThingsKeepTheirEmptySlotsOpen`**: The shipped rows. `slots` is empty, over 54 slots and no bounds, for `IngredientPouchContainer`, `LootChestContainer`, `FlyingChestContainer`, `DailyRewardContainer`, `ChallengeRewardContainer`, `ObjectiveRewardContainer`, `ItemBombRewardContainer`, `IngredientBombRewardContainer` and `EventContainer`, the containers whose empty slots take the player's things.
- **`bits`**: Helper: a `BitSet` of the given indices.
- **`aPlayersAccessorySlotIsPickedButMovableAndOtherPickedSlotsAreGlass`**: `panelsOf` picks the player's accessory slot but gives it no glass; another picked player slot gets the players' glass.
  - Over player slots 9 (an accessory) and 7 (the compass) picked, with 9 to 12 the accessories, a third slot, 20, unpicked, no container glass and no edits: `picked()` is `{30, 31}`, `glass()` equals `{31: Pane.PLAYERS}` (the compass is fixed, on white glass; the ring slot is not) and `inert()` is empty.
- **`aChestSlotNumberedLikeAnAccessoryIsNoAccessory`**: An accessory is a slot of the player's own inventory; a chest slot with the same number is not one.
  - With container slot 9 glazed gray and the player's 9 not picked: `picked()` is `{9}` (the chest's alone) and `glass()` equals `{9: Pane("gray", false)}`, its row's glass.
- **`onAFullScreenViewThePlayersSlotsAreTheContainersByMenuIndex`**: The player's slot 9 is an accessory and the player row's elsewhere; with `fullScreen` true it is menu slot 54, a button of Wynncraft's.
  - With the container glass `{54: gray, 65: white}`, slots at menu indices 54, 65 and 0, and the player's 9 picked: `picked()` is `{54, 65}` and `glass()` equals `{54: Pane("gray", false), 65: Pane("white", false)}`.
- **`aSlotWhollyUnderAnEditIsInertWhetherPickedOrNot`**: A slot whose square lies wholly inside a painted rectangle is inert; one outside it is not.
  - With the rectangle `[97, 17, 74, 36]` and no slot picked: the slot at (98, 18) is inert, the one at (8, 8) is not, and `picked()` is empty.
- **`theShippedInventoryEditsPaintOverTheCraftingGridResultAndOffhandAlone`**: The rectangles of `RetroModeManager.manifest().assets().imageEdits().get(INVENTORY_TEXTURE)`, and `InventoryMenu`'s slot positions.
  - For each of `(154, 28)` (the result), `(98, 18)`, `(116, 18)`, `(98, 36)`, `(116, 36)` (the grid) and `(77, 62)` (the offhand): `paintedOver(painted, x, y)` is true.
  - For each of `(8, 8)` and `(8, 62)` (armour), `(8, 84)` and `(152, 120)` (the inventory), `(8, 142)` and `(152, 142)` (the hotbar): it is false.
  - `paintedOver([Rect(97, 17, 74, 36)], 77, 62)` is false: the offhand answers when its own fill was refused.
  - `paintedOver([Rect(77, 62, 16, 15)], 77, 62)` is false: a slot only partly painted still shows.
  - `paintedOver([], 154, 28)` is false: nothing painted.

### `RetroStackModelsTest`

Test: [`RetroStackModelsTest.java`](../src/test/java/org/wynnvets/retro/render/RetroStackModelsTest.java) · Subject: [`RetroStackModels`](../src/client/java/org/wynnvets/retro/render/RetroStackModels.java)

`RetroStackModels` draws single stacks as another item. The suite pins the pure `modelFor(rows, name, partsOn)` against the shipped rows; swapping a stack's model needs a running client.

- **`activeBlessesIsTheNetherStarAndAnyOtherSplashPotionItself`**: `Active Blesses` gives `minecraft:nether_star`, and `Splash Potion` `null`.
- **`theGuildItemIsTheTotemAndAKeyOnTheSameItemIsNot`**: `Returners [Lv. 94]` gives `minecraft:totem_of_undying`, and `Animal Key` `null`.
- **`theTwoShieldIngredientsAreTheRealShieldWhateverWrapsTheirNames`**: Against the `minecraft:potion` rows, `Butterfly Buckler` in Wynncraft's spacing and `Router Shield` give `minecraft:shield`, and `Mega Fern` `null`.
- **`modelFor`**: Helper: the lookup with `RetroPart.all()`.
- **`aRowMatchesTheWholeName`**: `Active Blesses Extra` gives `null`.
- **`aRowOfAPartThatIsOffIsPassedOver`**: The shields' row is `crafting`'s and a row with no part `items`'.
  - With `crafting` off, `Router Shield` gives `null`.
  - With `crafting` off, `Active Blesses` still gives `minecraft:nether_star`.
  - With `items` off, `Active Blesses` gives `null`.

### `RetroStacksTest`

Test: [`RetroStacksTest.java`](../src/test/java/org/wynnvets/retro/render/RetroStacksTest.java) · Subject: [`RetroStacks`](../src/client/java/org/wynnvets/retro/render/RetroStacks.java)

`RetroStacks` makes the stacks retro draws for itself, the glass panes of the slot fills among them. The suite pins the package-private `paneId`, a `glass` colour's item id; making a stack needs Minecraft's item registry and is not tested.

- **`clearIsThePlainPaneAndADyeItsStainedPane`**: One colour per branch.
  - `RetroStacks.paneId("clear")` equals `glass_pane`.
  - `paneId("light_blue")` equals `light_blue_stained_glass_pane`.

## `org.wynnvets.retro.rules`

### `ModelRulesTest`

Test: [`ModelRulesTest.java`](../src/test/java/org/wynnvets/retro/rules/ModelRulesTest.java) · Subject: [`ModelRules`](../src/client/java/org/wynnvets/retro/rules/ModelRules.java), [`ModelStub`](../src/client/java/org/wynnvets/retro/rules/ModelStub.java)

`ModelRules` decides which stub replaces an item or potion model, which model an ingredient's stub parents and which vanilla equipment asset replaces one of Wynncraft's. The suite uses small parsed fixtures and pins item-model stubs of both kinds and their atlas, potion stubs, the equipment lookup, the ingredient lookup, the model stub that picks among those rules, what each stub tells the report, and the ingredient stem. What the shipped files decide is `ShippedItemModelsTest`'s, `ShippedEquipmentTest`'s and `ShippedPotionsTest`'s.

- **`anItemStubFillsItsRowsGroupsIn`**: The row `'minecraft:item/wynn/(\w+)_x'`, texture `'minecraft:item/$1'`, `handheld`, and `itemStub("minecraft:item/wynn/stick_x")`, which `assertInstanceOf` takes as a `ModelStub.TintProof`.
  - `art()` equals `"minecraft:item/stick"`.
  - `parent()` equals `ParentKind.HANDHELD`.
  - `atlas()` equals `Atlas.ITEMS`.
  - `parentModel()` equals `"vetsmod:item/retro/tint_proof_handheld_item"`.
  - `blank()` equals `"vetsmod:item/retro/blank"`.
- **`aBlockTextureGetsTheBlocksAtlasAndItsParent`**: A row drawing `minecraft:block/poppy`, `generated`; the stub is a `ModelStub.TintProof` (`assertInstanceOf`).
  - `atlas()` equals `Atlas.BLOCKS`.
  - `parentModel()` equals `"vetsmod:item/retro/tint_proof_generated_block"`.
  - `blank()` equals `"vetsmod:block/retro/blank"`.
- **`theFirstMatchingItemModelRowDecidesEvenWhenItsTextureFitsNoAtlas`**: A stub that mixed atlases would fail to bake, so a row whose texture is in neither atlas gives none, and a later row is not a fallback.
  - With a `trident` row drawing `minecraft:entity/trident` and a later `\w+` row drawing `minecraft:item/stick`, `itemStub("minecraft:item/wynn/trident")` is empty.
  - `itemStub("minecraft:item/wynn/spear")` equals `TintProof("minecraft:item/stick", HANDHELD, ITEMS)`.
  - `itemStub("minecraft:item/other/spear")` is empty: no row matches.
- **`aRowWithAModelStubsThatModelAndTheFirstMatchingRowDecidesAcrossBothKinds`**: A `model` row stubs that model alone, so the stack's dye tints it as it tints the vanilla item, and the first matching row decides whichever kind it is.
  - `itemStub("minecraft:item/wynn/armor/pale_leather_helmet")` equals `ItemParent("minecraft:item/leather_helmet")`.
  - `itemStub("minecraft:item/wynn/armor/leather")` equals `TintProof("minecraft:item/iron_helmet", GENERATED, ITEMS)`: the model row does not match, so the next row decides.
- **`atlasOfReadsTheTexturesFolder`**:
  - `Atlas.of(STONE)` equals `Optional.of(Atlas.BLOCKS)`.
  - `Atlas.of("minecraft:block/variants/stone_0")` equals `Optional.of(Atlas.BLOCKS)`.
  - `Atlas.of("minecraft:item/stick")` equals `Optional.of(Atlas.ITEMS)`.
  - `Atlas.of("vetsmod:item/retro/blank")` equals `Optional.of(Atlas.ITEMS)`: any namespace.
  - For each of `minecraft:entity/trident`, `HEART`, `minecraft:items/stick`, `minecraft:item`, `minecraft:item/`, `item/stick`, `:item/stick` and `null`: `Atlas.of` equals `Optional.empty()`.
- **`aPotionStubTintsTheVanillaLiquidItsFamilysColour`**: A potion model's stub pre-tints the vanilla liquid with its family's colour, for every fill and for Avomod's model.
  - `mana_full`'s `liquid()` equals `vetsmod:item/retro/potion/mana`, a copy of `minecraft:item/potion_overlay` in `0x385DC6`, and `mana_empty` gives the same stub.
  - `agility_half`'s liquid is a copy in `0xFFFFFF`.
  - `avomod2:item/potion_mana` gives the mana stub; `avomod2:item/potion_rainbow`, which has no row, gives none.
- **`anEquipmentAssetGoesToItsFirstMatchingRowsVanillaAssetOrStays`**: The rows `'minecraft:hidden': keep`, `'minecraft:(pale_)?(iron|gold)'` → `'minecraft:$2'`, `'minecraft:(pale_)?titanium'` → `'minecraft:netherite'` and a catch-all `'minecraft:\w+'` → `'minecraft:leather'`.
  - `equipmentAsset("minecraft:pale_iron")` equals `Optional.of("minecraft:iron")`.
  - `equipmentAsset("minecraft:gold")` equals `Optional.of("minecraft:gold")`.
  - `equipmentAsset("minecraft:titanium")` equals `Optional.of("minecraft:netherite")`.
  - `equipmentAsset("minecraft:hidden")` equals `Optional.empty()`: `keep`.
  - `equipmentAsset("minecraft:tan")` equals `Optional.of("minecraft:leather")`: a later row matches.
  - `equipmentAsset("wynn:tan")` equals `Optional.empty()`: no row.
- **`anIngredientsParentIsItsRow`**: The rows `gold_nugget: 'minecraft:item/gold_nugget'` and `ram_horn: keep`.
  - `ingredientParent("gold_nugget")` equals `Optional.of("minecraft:item/gold_nugget")`.
  - `ingredientParent("ram_horn")` equals `Optional.empty()`: `keep`.
  - `ingredientParent("pink_wool")` equals `Optional.empty()`: no row.
- **`aModelStubComesFromTheStemsRowThenPotionsThenItemModels`**: A `potions` family `mana` (`#385DC6`), one `item_models` row for `(potion|weapon|ingredient)/\w+` (iron shovel, `handheld`), and the ingredient rows `gold_nugget: 'minecraft:item/gold_nugget'` and `ram_horn: keep`.
  - `modelStub("minecraft:item/wynn/ingredient/gold_nugget")` equals `Ingredient("gold_nugget", "minecraft:item/gold_nugget")`.
  - `modelStub("minecraft:item/wynn/ingredient/ram_horn")` is empty: `keep`, and no `item_models` row is tried.
  - `modelStub("minecraft:item/wynn/ingredient/pink_wool")` equals `TintProof("minecraft:item/iron_shovel", HANDHELD, ITEMS)`: no row of its own, so its `item_models` row.
  - `modelStub("minecraft:item/wynn/potion/mana_empty")` equals `Potion("vetsmod:item/retro/potion/mana")`: potions before `item_models`.
  - `modelStub("minecraft:item/wynn/potion/agility_empty")` equals the iron shovel `TintProof`: a family with no `potions` row.
  - `modelStub("minecraft:item/wynn/weapon/spear")` equals the same `TintProof`.
  - `modelStub("minecraft:item/stick")` is empty: no rule.
- **`aModelStubNamesItsRuleAndWhatItDraws`**: Each kind of `ModelStub`, built directly.
  - `Ingredient("egg", "minecraft:item/egg")`: `rule()` equals `"ingredients"`, `art()` equals `"minecraft:item/egg"`.
  - `Potion("vetsmod:item/retro/potion/mana")`: `rule()` equals `"potions"`, `art()` equals `"vetsmod:item/retro/potion/mana"`.
  - `TintProof("minecraft:item/bow", BOW, ITEMS)`: `rule()` equals `"item_models (tint-proof)"`, `art()` equals `"minecraft:item/bow"`.
  - `ItemParent("minecraft:item/leather_boots")`: `rule()` equals `"item_models (model)"`, `art()` equals `"minecraft:item/leather_boots"`.
- **`anIngredientsStemIsWhatFollowsItsFolder`**: The static `ingredientStem`.
  - `ingredientStem("minecraft:item/wynn/ingredient/gold_nugget")` equals `"gold_nugget"`.
  - `ingredientStem("minecraft:item/wynn/potion/mana_full")` is null.
  - `ingredientStem("avomod2:item/wynn/ingredient/gold_nugget")` is null: Wynncraft's namespace only.
  - `ingredientStem(null)` is null.
- **`noLookupThrowsForNull`**: `ModelRules` with an `item_models` catch-all, an `equipment` catch-all and one ingredient row; every lookup of `null` answers empty and throws nothing.
  - `itemStub(null)`, `potionStub(null)`, `equipmentAsset(null)`, `ingredientParent(null)` and `modelStub(null)` each equal `Optional.empty()`.

### `OldClientRulesTest`

Test: [`OldClientRulesTest.java`](../src/test/java/org/wynnvets/retro/rules/OldClientRulesTest.java) · Subject: [`OldClientRules`](../src/client/java/org/wynnvets/retro/rules/OldClientRules.java)

`OldClientRules` answers which of today's textures an old client's rows take, and which rectangles of a texture are cleared. The suite builds the rows, with `ManifestFixtures.oldClientRow`, and the clears in the test.

- **`eachTextureTakesItsFirstMatchingRowInIdOrder`**: Three rows: the literal `minecraft:block/light_gray_wool` taking `minecraft:blocks/wool_colored_silver`, `'minecraft:block/(\w+)_wool'` taking `minecraft:blocks/wool_colored_$1`, and `'minecraft:entity/villager/type/\w+'` as a blank.
  - `targets(rows, today)` over `villager/type/plains`, `white_wool`, `stone` and `light_gray_wool` equals `[Target(light_gray_wool, wool_colored_silver, 0), Target(white_wool, wool_colored_white, 1), Target(villager/type/plains, null, 2)]`: the first matching row wins (light gray wool matches the second row too), `$1` is filled in, a blank's file is null, and the order is the ids' own, not the order they were given in.
  - `stone` has no target.
- **`everyMatchingClearRowAddsItsRectangles`**: Two clear rows: `Rect(32, 0, 32, 18)` for `minecraft:entity/villager/\w+`, and `Rect(0, 62, 28, 2)` for `villager` or `farmer`.
  - `clears(clears, "minecraft:entity/villager/villager")` equals `[Rect(32, 0, 32, 18), Rect(0, 62, 28, 2)]`.
  - Of `minecraft:entity/villager/smith` it equals `[Rect(32, 0, 32, 18)]`.
  - Of `minecraft:block/stone` it equals `List.of()`.

### `PartFilterTest`

Test: [`PartFilterTest.java`](../src/test/java/org/wynnvets/retro/rules/PartFilterTest.java) · Subject: [`PartFilter`](../src/client/java/org/wynnvets/retro/rules/PartFilter.java)

`PartFilter` decides, from the `parts` rows and the parts that are on, what a generation leaves out. The suite uses a fixture of `blocks`, `weapons` and a catch-all `items`, and pins the first-row rule, what no row owns, and the `items` exception for shared art.

- **`off`**: Helper: a filter with the given parts off.
- **`itKnowsWhichPartsAreOnAndWhetherAllAre`**:
  - With none off, `allOn()` and `on(HUD)` are true.
  - With `hud` off, `allOn()` and `on(HUD)` are false.
  - `on(ITEMS)` is true.
- **`theFirstRowInFileOrderOwnsAModel`**: A weapon and a key.
  - With `weapons` off, the weapon is off and the key on.
  - With `items` off, the weapon is on, since the row above the catch-all owns it, and the key off.
- **`anIdNoRowOwnsCannotBeTurnedOff`**: With every part off: a model no row's models match, a texture and a setting no row names are on.
- **`aSettingFollowsThePartThatNamesItsFeature`**:
  - `WeaponFeature` is off with `weapons` off.
  - It is on with `items` off.
- **`aTextureFollowsItsOwnerUnlessAnOnPartDrawsIt`**:
  - `block/stone` is off with `blocks` off.
  - It is on with `items` off.
  - It stays off with `blocks` off when `drawnOn` has it: an ingredient's icon of stone does not repaint the world.
  - `item/stick` is off with `items` off.
  - It is on with `items` off when `drawnOn` has it.
- **`aTextureNoModelSharesFollowsItsOwner`**: The one-argument `textureOn`.
  - `block/stone` with `blocks` off is off.
  - With `items` off it is on.
- **`anItemsTextureAnOffPartDrawsStaysOffUnlessAnOnPartDrawsItToo`**: With `crafting` off and `items` on.
  - `item/stick` in `drawnOff` is off.
  - In both `drawnOn` and `drawnOff` it is on.
  - `item/bow`, in neither, is on.
  - `block/stone` in `drawnOff` is on: the exception is `items`' alone.
- **`withEveryPartOnNothingIsLeftOut`**: A weapon, its feature, and `item/stick` in `drawnOff` are all on.

### `RetroAssetIdsTest`

Test: [`RetroAssetIdsTest.java`](../src/test/java/org/wynnvets/retro/rules/RetroAssetIdsTest.java) · Subject: [`RetroAssetIds`](../src/client/java/org/wynnvets/retro/rules/RetroAssetIds.java)

`RetroAssetIds` is the one place that spells the ids the retro pack generates. The expected ids are literals, so a change to a template fails here even though every caller shares it. That the ingredients file's `vetsmod:` rows name accessories `accessory_tiers` generates is `ShippedItemModelsTest#everyIngredientModelShipsOrIsGenerated`'s.

- **`anOverhealthHeartsSpriteIsItsTextureInTheGuiAtlas`**: `overhealthSprite("orange", HEART_FULL)` equals `vetsmod:retro/heart/orange_full`; `overhealthTexture("green", HEART_HALF)` equals `vetsmod:gui/sprites/retro/heart/green_half`.
- **`anItemDefinitionsCopyIsInVetsmodsNamespaceUnderTheItemsOwnId`**: The static `itemDefinitionCopy`, the id the pack copies a `gear_box_icons` item's vanilla definition to.
  - `itemDefinitionCopy("minecraft:iron_shovel")` equals `"vetsmod:retro/minecraft/iron_shovel"`.
  - `itemDefinitionCopy("avomod2:potion_mana")` equals `"vetsmod:retro/avomod2/potion_mana"`: any namespace keeps its own folder.
  - `itemDefinitionCopy("iron_shovel")` is null: no namespace.
  - `itemDefinitionCopy("minecraft:")` is null: no path.
  - `itemDefinitionCopy(":iron_shovel")` is null: an empty namespace.
  - `itemDefinitionCopy(null)` is null.
- **`theLegacyStyleIsWhatTheRuleFilesCopy`**: The style's sprites are the real `wynncraft_copies`' copies of Wynncraft's unique style.
  - `LEGACY_TOOLTIP_STYLE` equals `"vetsmod:legacy"`.
  - For each sprite of the package-private `LEGACY_TOOLTIP_SPRITES`: `RetroManifest.load().assets().wynncraftCopies().get(sprite)` equals the sprite with `vetsmod:` turned to `minecraft:` and `legacy_` to `unique_`.
- **`anAccessorysItemAndAssetShareOnePath`**: One path names an accessory's item definition, model and texture.
  - `accessoryPath("RING", "gold")` equals `retro/accessory/ring_gold`.
  - `accessoryItem("NECKLACE", "iron")` equals `vetsmod:retro/accessory/necklace_iron`.
  - `generatedAsset(accessoryPath("RING", ACCESSORY_EMPTY))` equals `vetsmod:item/retro/accessory/ring_empty`.
- **`anOutlinedIconsItemAndAssetShareOnePath`**: The same for an outlined icon.
  - `outlinedIconPath("WEAPON_TOME")` equals `retro/icon/weapon_tome`.
  - `outlinedIconItem("SPEAR")` equals `vetsmod:retro/icon/spear`.
  - `generatedAsset(outlinedIconPath("SPEAR"))` equals `vetsmod:item/retro/icon/spear`.
- **`aTableCopyNamesItsFamilyOrActivity`**: A table's copies live under `material/` and `book/`.
  - `materialCopy("paper", "oak")` equals `vetsmod:item/retro/material/paper_oak`.
  - `bookCopy("raid", "locked")` equals `vetsmod:item/retro/book/raid_locked`.
- **`aStubsParentAndBlankFollowItsKindAndAtlas`**: The tint-proof parent and the blank are named by parent kind and atlas.
  - `tintProofParent(HANDHELD, ITEMS)` equals `vetsmod:item/retro/tint_proof_handheld_item`; `(GENERATED, BLOCKS)` equals `...tint_proof_generated_block`.
  - `blank(ITEMS)` equals `vetsmod:item/retro/blank` and `blank(BLOCKS)` equals `vetsmod:block/retro/blank`.

### `RuleUsageTest`

Test: [`RuleUsageTest.java`](../src/test/java/org/wynnvets/retro/rules/RuleUsageTest.java) · Subject: [`RuleUsage`](../src/client/java/org/wynnvets/retro/rules/RuleUsage.java)

`RuleUsage` counts, per row of the rule file, the ids it decided, for the retro report. Its ranking of the sections must mirror `TextureRules.decide` and `ModelRules.modelStub`; the suite pins the counts.

- **`usageCountsWhatEachRowDecidedBelowTheSectionsAboveIt`**: Rules with every section `RuleUsage.of` counts: `sources` rows `'minecraft:entity/.*'`, `'.*'` and `'minecraft:block/.*'` (each `[vanilla]`); `keep_wynncraft` `minecraft:block/tripwire` and `minecraft:block/gone`; a tint `'minecraft:block/(tripwire|purpur_block)'` (`auto`); aliases `'minecraft:block/variants/stone_\d+'` to `minecraft:block/stone` and `'minecraft:block/purpur_block'` to `minecraft:block/oak_planks`; `same_name` `minecraft:block/.*` and `minecraft:item/.*`; the layer group `minecraft:block/variants/.*`; a `potions` family `mana`; `item_models` rows `'minecraft:item/wynn/potion/\w+'` and `'minecraft:item/wynn/\w+/\w+'`; `equipment` rows `'minecraft:(pale_)?iron'` and `'minecraft:tan': keep`; and the ingredient row `gold_nugget`. It is given the textures `minecraft:block/tripwire`, `purpur_block`, `STONE`, `variants/stone_1`, `variants/stone_2` and a null; the models `potion/mana_full`, `weapon/idol`, `ingredient/gold_nugget`, `ingredient/pink_wool` and a null; and the equipment assets `iron`, `pale_iron` and `shaman`.
  - `usage.rows()` equals, in order: `sources` `minecraft:entity/.*` 0, `.*` 5 and `minecraft:block/.*` 0 (the earlier catch-all decides, and the null is skipped); `keep_wynncraft` `minecraft:block/tripwire` 1 and `minecraft:block/gone` 0; `tints` `minecraft:block/(tripwire|purpur_block)` 1 (the kept tripwire is not offered); `aliases` `minecraft:block/variants/stone_\d+` 2 and `minecraft:block/purpur_block` 0 (the tint took it); `same_name` `minecraft:block/.*` 1 (`STONE` alone reaches it) and `minecraft:item/.*` 0; `layer_groups` `minecraft:block/variants/.*` 2 (over every texture); `potions` `minecraft:item/wynn/potion/mana_(empty|half|full)` 1; `item_models` `minecraft:item/wynn/potion/\w+` 0 (potions took it) and `minecraft:item/wynn/\w+/\w+` 1 (the idol; the ingredients are not offered); `equipment` `minecraft:(pale_)?iron` 2 and `minecraft:tan` 0.
  - `usage.equipmentWithoutRow()` equals `["minecraft:shaman"]`.
  - `usage.stemsWithoutRow()` equals `["pink_wool"]`.

### `TextureRulesTest`

Test: [`TextureRulesTest.java`](../src/test/java/org/wynnvets/retro/rules/TextureRulesTest.java) · Subject: [`TextureRules`](../src/client/java/org/wynnvets/retro/rules/TextureRules.java), [`PackFacts`](../src/client/java/org/wynnvets/retro/rules/PackFacts.java)

`TextureRules` decides whether a texture is replaced, how and from which source. The suite uses small parsed fixtures and a `PackFacts` built from sets, and pins the texture precedence (`keep_wynncraft`, then tints, then aliases, then `same_name`, then the automatic keep of a transparent texture), a tint's source, `$n` substitution and gap, an alias's `$n` substitution and its missing-target gap, the source order, the transparency question staying lazy, and layer groups replaced whole or not at all. What the shipped files decide is `ShippedTexturesTest`'s.

- **`theFirstMatchingSourcesRowGivesTheOrder`**: Rows for `entity/.*` `[programmer_art, vanilla]`, then `entity/chest/.*` `[vanilla]`, then `block/.*` `[vanilla, programmer_art]`.
  - `sourceOrder("minecraft:entity/chest/normal")` equals `[PROGRAMMER_ART, VANILLA]`: the earlier, broader row wins.
  - `sourceOrder(STONE)` equals `[VANILLA, PROGRAMMER_ART]`.
  - `sourceOrder("minecraft:item/stick")` equals `List.of()`: no row matches.
- **`sameNameCopiesFromTheFirstSourceThatHasTheTexture`**: `same_name` `minecraft:block/.*` with chests read from vanilla and `.*` from `[programmer_art, vanilla]`, and Wynncraft shipping `STONE`.
  - With both sources holding `STONE`, `decide(STONE)` equals `copy(STONE, PROGRAMMER_ART)`.
  - With only vanilla holding it, it equals `copy(STONE, VANILLA)`: without it the next source answers.
- **`aSourceTheRowDoesNotListIsNeverRead`**: A chest texture only Programmer Art has is not copied, since chests read vanilla alone.
  - `decide("minecraft:entity/chest/normal")` equals `keep(NO_RULE)`.
- **`withNoSourcesRowNothingIsCopied`**: Without a `sources` section `same_name` copies nothing, though every source has the texture.
  - `decide(STONE)` equals `keep(NO_RULE)`.
- **`aTextureWynncraftDoesNotShipIsReplacedAllTheSame`**: 2013 art replaces vanilla art Wynncraft leaves alone.
  - With `same_name` `minecraft:item/.*`, Wynncraft shipping nothing, and Programmer Art and vanilla holding `minecraft:item/stick`: `decide` equals `copy("minecraft:item/stick", PROGRAMMER_ART)`.
- **`aTransparentHudHeartWithASameNameRuleResolvesToTheSource`**: Wynncraft ships `HEART` blank, and Programmer Art and vanilla have it. The automatic keep loses to an explicit rule.
  - With `same_name` `minecraft:gui/sprites/hud/heart/.*`, `decide(HEART)` equals `copy(HEART, PROGRAMMER_ART)`.
  - With `same_name` `minecraft:block/.*` instead, it equals `keep(TRANSPARENT)`.
- **`keepWynncraftBeatsAnAliasAndSameName`**: `keep_wynncraft`, an alias and `same_name` all cover `minecraft:block/tripwire`, which Wynncraft ships blank and every source has, as it has the alias target.
  - `decide("minecraft:block/tripwire")` equals `keep(KEEP_WYNNCRAFT)`.
- **`anAliasBeatsSameName`**: The alias `minecraft:block/variants/stone_\d+` to `minecraft:block/stone` and `same_name` `minecraft:block/.*`; Programmer Art has both the variant and `STONE`.
  - `decide("minecraft:block/variants/stone_0")` equals `copy(STONE, PROGRAMMER_ART)`.
- **`anAliasWhoseTargetNoSourceHasIsAGapAndSameNameIsNotTried`**: The alias target `minecraft:block/chain` is nowhere, while Programmer Art has the variant itself and Wynncraft ships it blank.
  - `decide("minecraft:block/variants/chain")` equals `keep(NO_SOURCE)`.
  - `packs.transparencyAsked` equals `List.of()`: the automatic keep is not tried either.
- **`sameNameWithNoSourceFallsThroughToTheAutomaticKeep`**: A Wynncraft-only texture under `same_name`'s folder.
  - With Wynncraft shipping `minecraft:block/variants/dark_stone` painted, `decide` equals `keep(NO_RULE)`.
  - With Wynncraft shipping it blank, `decide` equals `keep(TRANSPARENT)`.
- **`transparencyIsAskedOnlyOfAShippedTextureNoRuleReplaced`**: Wynncraft ships the tripwire (kept by `keep_wynncraft`), `STONE` (copied by `same_name` from Programmer Art) and `dark_stone`, all blank; `minecraft:block/dirt` is not shipped.
  - After deciding the tripwire, `STONE` and dirt, `transparencyAsked` equals `List.of()`.
  - After also deciding `dark_stone`, it equals `List.of("minecraft:block/variants/dark_stone")`.
- **`aTintStartsFromItsSourceOrTheTextureItselfFromTheFirstSourceThatHasIt`**: A `note_block` row `{match: oak_log}` and a `purpur_\w+` row from `oak_log`, `'#808080'` at strength 0.5; Programmer Art and vanilla have the note block and the oak log.
  - `decide("minecraft:block/note_block")` equals `Tint(note_block, PROGRAMMER_ART, Match(oak_log), 1, 1)`: the texture itself, from the first source that has it, at full strength and contrast.
  - `decide("minecraft:block/purpur_block")` equals `Tint(oak_log, PROGRAMMER_ART, Colour(0x808080), 0.5, 1)`: a texture no source has, made from another's.
- **`aTintCarriesItsContrastAndARowWithoutATintKeepsTheSourcesColour`**: A `furnace_side` row `{match: stone_bricks}` at contrast 0.45 and a `furnace_front` row with only `contrast: 0.65`, under `same_name: ['minecraft:block/.*']`; Programmer Art has the two faces and the stone bricks.
  - `decide(furnace_side)` equals `Tint(furnace_side, PROGRAMMER_ART, Match(stone_bricks), 1, 0.45)`.
  - `decide(furnace_front)` equals `Tint(furnace_front, PROGRAMMER_ART, Unchanged(), 1, 0.65)`: a contrast-only row beats `same_name`, its source the texture itself.
- **`aLikeCarriesTheDecisionOfTheRowItNamesWhateverKeepWynncraftSaysOfIt`**: Under `LIKE`, Programmer Art has `dispenser_front` and vanilla has `old_side` and `side_bricks`; the named row's group fills its source and match texture from `furnace_side`.
  - `decide(dispenser_front)` equals `Tint(dispenser_front, PROGRAMMER_ART, Like(furnace_side), 0.5, 0.45, Tint(old_side, VANILLA, Match(side_bricks), 0.5, 0.45))`: its own source, with the named row's strength, contrast and decision.
  - `decide(furnace_side)` equals `Keep(KEEP_WYNNCRAFT)`: the named texture itself is kept, and the like still takes its row's change.
- **`aLikeIsAGapWhenNoSourceHasItsOwnSourceOrWhatTheNamedRowReads`**: Under `LIKE`, each of the three textures read is left out of vanilla in turn.
  - With vanilla holding `old_side` and `side_bricks` only, `decide(dispenser_front)` equals `Keep(NO_SOURCE)`: its own source.
  - With vanilla holding `dispenser_front` and `side_bricks` only, the same: the named row's source.
  - With vanilla holding `dispenser_front` and `old_side` only, the same: the named row's match texture.
- **`aTintFillsItsGroupsIntoItsSourceAndTheTextureItMeasures`**: A dark-variant row, `'minecraft:block/variants/dark_(\w+?)(_\d+)?'` from `'minecraft:block/$1'` with `{relative_to: 'minecraft:block/$1'}`, and a `'minecraft:block/(\w+)_tinted'` row with `{match: 'minecraft:block/$1'}`; vanilla has `STONE` and `sand_tinted`.
  - `decide("minecraft:block/variants/dark_stone_1")` equals `Tint(STONE, VANILLA, RelativeTo(STONE), 1, 1)`.
  - `decide("minecraft:block/sand_tinted")` equals `keep(NO_SOURCE)`: its match, `minecraft:block/sand`, is in no source.
- **`aTintBeatsAnAliasAndSameNameButNotKeepWynncraft`**: A tint from `STONE` (`auto`), an alias and `same_name` all cover `minecraft:block/purpur_block`, which Wynncraft ships and every source has, as it has `STONE`.
  - `decide(purpur_block)` equals `Tint(STONE, PROGRAMMER_ART, Auto(), 1, 1)`.
  - With `keep_wynncraft` `minecraft:block/purpur_\w+` added, it equals `keep(KEEP_WYNNCRAFT)`.
- **`aTintWhoseSourceNoSourceHasIsAGapAndTheRulesBelowAreNotTried`**: A tint of `minecraft:block/x` from `minecraft:entity/chest/normal`, which only Programmer Art has (a chest's sources are vanilla alone), above an alias and `same_name` that could copy it; Wynncraft ships `x` blank.
  - `decide("minecraft:block/x")` equals `keep(NO_SOURCE)`.
  - `packs.transparencyAsked` equals `List.of()`: nor the automatic keep.
- **`aTintedMemberOfALayerGroupCountsAsReadFromItsSource`**: The wolf's body by `same_name` and its collar by a tint `'#FF0000'`, in the layer group `minecraft:entity/wolf/.*`; Wynncraft ships both.
  - With Programmer Art holding both, the body equals `copy(body, PROGRAMMER_ART)`.
  - The collar equals `Tint(collar, PROGRAMMER_ART, Colour(0xFF0000), 1, 1)`: one source, so the group is whole.
  - With the collar in vanilla only, the body equals `keep(LAYER_GROUP)`.
  - The collar equals `keep(LAYER_GROUP)` too.
- **`anAliasFillsItsGroupsIn`**: Three alias rows with groups; vanilla has every target.
  - `decide("minecraft:block/variants/cobweb_2")` equals `copy("minecraft:block/cobweb", VANILLA)`, by `$1` of `(\w+)_(\d+)`.
  - `decide("minecraft:item/a_to_b")` equals `copy("minecraft:item/b_a", VANILLA)`, by `$2_$1`: groups in any order.
  - `decide("minecraft:block/x")` equals `copy("minecraft:block/y", VANILLA)`: an optional group that took no part inserts nothing.
  - `decide("minecraft:block/x_2")` equals `copy("minecraft:block/y_2", VANILLA)`.
- **`theFirstMatchingAliasDecides`**: An exact `stone_0` row, to `andesite`, above a `stone_\d+` row, to `stone`.
  - `decide("minecraft:block/variants/stone_0")` equals `copy("minecraft:block/andesite", VANILLA)`.
  - `decide("minecraft:block/variants/stone_1")` equals `copy(STONE, VANILLA)`.
- **`anAliasReadsItsTargetFromTheTargetsSources`**: A block alias to `minecraft:entity/chest/normal`, which Programmer Art and vanilla both have.
  - `decide("minecraft:block/fake_chest")` equals `copy("minecraft:entity/chest/normal", VANILLA)`: the sources row is about the file read, so a chest target skips Programmer Art.
- **`aGroupFromOneSourceIsCopiedWhole`**: Wynncraft ships the body and the farmer; Programmer Art has all three members.
  - `decideAll([VILLAGER, FARMER, PLAINS])` equals the map of each to `copy(<id>, PROGRAMMER_ART)`.
- **`aGroupWhoseCopiesComeFromDifferentSourcesIsNotCopiedAtAll`**: Programmer Art has the body and `COW`, vanilla has all three, so the farmer alone would come from vanilla.
  - `decisions.get(VILLAGER)` equals `keep(LAYER_GROUP)`.
  - `decisions.get(FARMER)` equals `keep(LAYER_GROUP)`.
  - `decisions.get(COW)` equals `copy(COW, PROGRAMMER_ART)`: a texture outside the group is untouched.
- **`aMemberWynncraftShipsThatStaysKeepsTheWholeGroup`**: Wynncraft's layer would stay under or over the copied ones.
  - With Wynncraft shipping both and only vanilla holding the body, `decisions.get(VILLAGER)` equals `keep(LAYER_GROUP)`.
  - `decisions.get(FARMER)` equals `keep(NO_RULE)`: its own reason stays.
  - With vanilla holding both and a `keep_wynncraft` row for `FARMER`, `kept.get(VILLAGER)` equals `keep(LAYER_GROUP)`.
  - `kept.get(FARMER)` equals `keep(KEEP_WYNNCRAFT)`.
- **`aMemberWynncraftDoesNotShipNeedNotBeCopied`**: Wynncraft ships only the body, which Programmer Art has; `PLAINS` is nowhere.
  - `decisions.get(VILLAGER)` equals `copy(VILLAGER, PROGRAMMER_ART)`.
  - `decisions.get(PLAINS)` equals `keep(NO_RULE)`.
- **`decideAloneLeavesLayerGroupsToDecideAll`**: The body in Programmer Art and the farmer in vanilla only, which `decideAll` would keep.
  - `decide(VILLAGER)` equals `copy(VILLAGER, PROGRAMMER_ART)`.
- **`decideAllKeepsTheInputOrderAndCannotBeModified`**:
  - The keys of `decideAll([FARMER, COW, VILLAGER])` are `[FARMER, COW, VILLAGER]`, in that order.
  - `decisions.remove(COW)` throws `UnsupportedOperationException`.
- **`noLookupThrowsForNull`**: Texture rules with a tint, `same_name` and `layer_groups` rows, and vanilla holding `STONE`.
  - `sourceOrder(null)` equals `List.of()`.
  - `decide(null, packs)` equals `keep(NO_RULE)`.
  - `decideAll([STONE, null], packs)` equals `{STONE: copy(STONE, VANILLA)}`: the null id is skipped.
  - `firstSourceWith(null, packs)` is null.

## `org.wynnvets.util`

### `AtomicFoldersTest`

Test: [`AtomicFoldersTest.java`](../src/test/java/org/wynnvets/util/AtomicFoldersTest.java) · Subject: [`AtomicFolders`](../src/client/java/org/wynnvets/util/AtomicFolders.java)

`AtomicFolders.install(target, files)` writes a folder whole or not at all: under a temporary name beside `target`, then renamed, then it deletes the other folders beside it, older ones and temporary ones a day old. The suite runs it under a `@TempDir` with one file, `FILE` (`assets/minecraft/textures/block/white_wool.png`) holding `BYTES` (`{1, 2, 3}`), and counts a folder's entries with `entries(folder)`.

- **`anInstallDeletesOlderFoldersAndAbandonedOnesButNotOneBeingWritten`**: Beside `current`: an installed `old` folder, a `current.tmp-abandoned` folder last modified two days ago, and a fresh `current.tmp-writing` folder; then `install(current, {FILE: BYTES})`.
  - `current`'s `FILE` holds `BYTES`.
  - `old` does not exist: an older folder.
  - `current.tmp-abandoned` does not exist: a temporary folder a day old.
  - `current.tmp-writing` does exist: one another game may still be writing.
- **`aFolderThatAlreadyHasItsNameIsKept`**: `install` twice under one name, the second time with the bytes `{9}`.
  - The file in the folder holds `BYTES`: the first bytes.
  - `entries(parent)` equals 1: no temporary folder is left.
- **`aFileOutsideTheFolderIsRefusedAndNothingIsLeft`**: `install` of a file named `../outside.png` throws `IOException`.
  - `entries(parent)` equals 0: neither the file nor the temporary folder.

### `ConfigValueTextTest`

Test: [`ConfigValueTextTest.java`](../src/test/java/org/wynnvets/util/ConfigValueTextTest.java) · Subject: [`ConfigValueText`](../src/client/java/org/wynnvets/util/ConfigValueText.java)

`ConfigValueText` renders a "this config key is currently that value" chat line for boolean, int, tri-state and string values, with a `Form` (list or single, controlling indent) and a `Verb` (equals, set to, reset to). The suite pins that every line is a gray label run with exactly one flat value sibling, the value colour for each kind, and that form and verb vary independently. A shared `assertLine` helper checks the full text, the sibling count, the gray label, the value colour and that the value has no siblings of its own. It does not pin which form and verb any real call site passes.

Asserting helpers:

- **`assertLine`**: Given a line component, a label, a value text and a value `ChatFormatting`: the line's `getString()` equals `label + valueText`; the line has exactly 1 sibling; the line's own style colour value equals `ChatFormatting.GRAY`'s colour; the sibling's `getString()` equals `valueText`; the sibling's style colour value equals `valueColour`'s colour; the sibling has 0 siblings of its own (the value is flat).

Tests:

- **`listFormIndentsAndSingleFormDoesNot`**: A boolean line in `LIST` form starts with two spaces and in `SINGLE` form does not, with a green `true` value either way.
  - `assertLine` on `ConfigValueText.booleanLine(Form.LIST, "printMOTD", Verb.EQUALS, true)` with label `"  printMOTD = "` (two leading spaces), value text `"true"`, value colour `GREEN`.
  - `assertLine` on `ConfigValueText.booleanLine(Form.SINGLE, "printMOTD", Verb.EQUALS, true)` with label `"printMOTD = "` (no indent), value text `"true"`, value colour `GREEN`.
- **`allThreeVerbsRender`**: An int line renders ` = `, ` set to ` and ` reset to ` separators for the three verbs, each with an aqua value.
  - `assertLine` on `ConfigValueText.intLine(Form.SINGLE, "glintOpacity", Verb.EQUALS, 69L)` with label `"glintOpacity = "`, value text `"69"`, value colour `AQUA`.
  - `assertLine` on `ConfigValueText.intLine(Form.SINGLE, "glintOpacity", Verb.SET_TO, 69L)` with label `"glintOpacity set to "`, value text `"69"`, value colour `AQUA`.
  - `assertLine` on `ConfigValueText.intLine(Form.SINGLE, "glintOpacity", Verb.RESET_TO, 69L)` with label `"glintOpacity reset to "`, value text `"69"`, value colour `AQUA`.
- **`formAndVerbCompose`**: A `LIST` form with the `RESET_TO` verb gives `"  printANNI reset to "` followed by a red `false`.
  - `assertLine` on `ConfigValueText.booleanLine(Form.LIST, "printANNI", Verb.RESET_TO, false)` with label `"  printANNI reset to "` (two leading spaces), value text `"false"`, value colour `RED`.
- **`booleanLine_isGreenWhenTrueAndRedWhenFalse`**: A true value renders green and a false value renders red.
  - `assertLine` on `ConfigValueText.booleanLine(Form.SINGLE, "handleSpoilers", Verb.SET_TO, true)` with label `"handleSpoilers set to "`, value text `"true"`, value colour `GREEN`.
  - `assertLine` on `ConfigValueText.booleanLine(Form.SINGLE, "handleSpoilers", Verb.SET_TO, false)` with label `"handleSpoilers set to "`, value text `"false"`, value colour `RED`.
- **`intLine_isAquaWhateverTheNumber`**: For 0, 50, 100, -1 and `Long.MAX_VALUE`, the value text is the number and the colour is always aqua.
  - For each `value` in `0L`, `50L`, `100L`, `-1L`, `Long.MAX_VALUE`: `assertLine` on `ConfigValueText.intLine(Form.SINGLE, "glintOpacity", Verb.EQUALS, value)` with label `"glintOpacity = "`, value text `String.valueOf(value)`, value colour `AQUA`.
- **`triStateLine_rendersNullAsAYellowDefault`**: A `null` tri-state renders the word `default` in yellow.
  - `assertLine` on `ConfigValueText.triStateLine(Form.LIST, "vetsAnniRsvp", Verb.EQUALS, null)` with label `"  vetsAnniRsvp = "` (two leading spaces), value text `"default"`, value colour `YELLOW`.
- **`triStateLine_matchesBooleanLineExactlyWhenSet`**: For true and false, the tri-state line has the same text, sibling count and value colour as the boolean line.
  - For each `value` in `true`, `false`: `tri.getString()` equals `bool.getString()`, where `tri` = `triStateLine(Form.SINGLE, "vetsAnniRsvp", Verb.SET_TO, value)` and `bool` = `booleanLine` with the same arguments.
  - For each `value` in `true`, `false`: `tri.getSiblings().size()` equals `bool.getSiblings().size()`.
  - For each `value` in `true`, `false`: the first sibling's style colour value of `tri` equals that of `bool`.
- **`stringLine_appendsANamedColourValueUntouched`**: A pre-styled aqua `diamond` value is appended as given after the list-form label.
  - `assertLine` on `ConfigValueText.stringLine(Form.LIST, "legacyItemForegroundSprite", Verb.EQUALS, sprite)`, where `sprite` is the literal `diamond` styled `AQUA`, with label `"  legacyItemForegroundSprite = "` (two leading spaces), value text `"diamond"`, value colour `AQUA`.
- **`stringLine_preservesAnArbitraryRgbAndDoesNotLeakTheLabelStyleIntoIt`**: A value styled with RGB `0x663399` keeps that colour, while the label stays gray, with one value sibling.
  - `line.getString()` equals `"vetsAnniGradientTop reset to rebeccapurple"`, where `line` = `ConfigValueText.stringLine(Form.SINGLE, "vetsAnniGradientTop", Verb.RESET_TO, colour)` and `colour` is the literal `rebeccapurple` styled with RGB `0x663399`.
  - `line.getSiblings().size()` equals 1.
  - `line.getStyle().getColor().getValue()` equals `ChatFormatting.GRAY`'s colour int (the label is gray).
  - The first sibling's style colour value equals `0x663399` (the supplied RGB is kept, not mapped to a named colour).

### `DurationsTest`

Test: [`DurationsTest.java`](../src/test/java/org/wynnvets/util/DurationsTest.java) · Subject: [`Durations`](../src/client/java/org/wynnvets/util/Durations.java)

`Durations` spells a stopwatch reading and a wait. The suite pins the padding, that the minutes run on past an hour, and the floor at zero.

- **`minutesSeconds_padsTheSecondsAndNotTheMinutes`**: The seconds always have two digits.
  - `minutesSeconds` of 0, 7, 60 and 205 equals `0:00`, `0:07`, `1:00` and `3:25`.
- **`minutesSeconds_doesNotRollOverIntoHours`**: An hour or more stays in minutes.
  - `minutesSeconds(4321)` equals `72:01`.
- **`hoursMinutes_padsTheMinutesAndDropsTheSeconds`**: A wait reads to the minute.
  - `hoursMinutes` of 359, 59400 and -5 equals `0h 05m`, `16h 30m` and `0h 00m`.
- **`minutesSeconds_readsATimeBelowZeroAsZero`**: Below zero reads as nothing.
  - `minutesSeconds(-5)` equals `0:00`.

### `HttpClientsTest`

Test: [`HttpClientsTest.java`](../src/test/java/org/wynnvets/util/HttpClientsTest.java) · Subject: [`HttpClients`](../src/client/java/org/wynnvets/util/HttpClients.java)

`HttpClients.text()` is the body handler of every answer the mod reads as text. The suite gets real answers from a `LocalHttpServer`.

- **`anAnswerComesAsText`**: UTF-8 text and an empty body.
  - The body of an answer with the bytes of `‼ hé` equals it.
  - The body of an empty answer is `""`.
- **`anAnswerAtTheLimitIsReadAndOneOverItFails`**: Bodies of `MAX_TEXT_BYTES` bytes and of one more.
  - At the limit, the text has that many characters.
  - Over it, the send throws `IOException`.

### `JsonTest`

Test: [`JsonTest.java`](../src/test/java/org/wynnvets/util/JsonTest.java) · Subject: [`Json`](../src/client/java/org/wynnvets/util/Json.java)

`Json` holds the mod's shared Gson instance, four tolerant field accessors over an already-parsed `JsonObject` (`optString`, `stringOrNull`, `stringOrEmpty` and `optInt`) and two strict boolean tests (`isTrue` and `isFalse`). For the accessors the suite pins one policy: a missing key, JSON null, wrong-typed value or null receiver gives the caller's fallback, plus the Gson quirks that still pass through (primitives coerce, a one-element array is unwrapped, `optInt` truncates and narrows). It checks return values only: the warn logged on wrong-typed values and null receivers is not asserted because there is no log-capture seam.

- **`optString_readsAStringVerbatimAndIgnoresTheFallback`**: A present string is returned as is, and an empty string is a present value, not a miss.
  - `Json.optString(withString("value"), "k", "fb")` equals `"value"` (`withString(v)` builds a `JsonObject` with property `k` set to the string `v`)
  - `Json.optString(withString(""), "k", "fb")` equals `""` (an empty string is a present value, not a miss)
- **`optString_coercesPrimitivesRatherThanRejectingThem`**: A numeric `42` reads as `"42"` and a boolean `true` reads as `"true"`, with no fallback.
  - `Json.optString(number, "k", "fb")` equals `"42"` (`number` is an object with `k` set to the number 42)
  - `Json.optString(bool, "k", "fb")` equals `"true"` (`bool` is an object with `k` set to the boolean true)
- **`optString_missingKeyAndJsonNullBothGiveTheFallback`**: An absent key and a JSON null both return the fallback.
  - `Json.optString(new JsonObject(), "k", "fb")` equals `"fb"` (key missing)
  - `Json.optString(withValue(JsonNull.INSTANCE), "k", "fb")` equals `"fb"` (`withValue(e)` builds an object with `k` set to element `e`; here `k` is JSON null)
- **`optString_aWrongTypedValueGivesTheFallback`**: An object value and a two-element array both return the fallback.
  - `Json.optString(withValue(new JsonObject()), "k", "fb")` equals `"fb"` (`k` is an object)
  - `Json.optString(withValue(array("a", "b")), "k", "fb")` equals `"fb"` (`k` is a two-element array of strings)
- **`optString_aNullReceiverGivesTheFallback`**: A `null` object returns the fallback instead of throwing.
  - `Json.optString(null, "k", "fb")` equals `"fb"`
- **`optString_aSingletonArrayIsUnwrappedByGsonRatherThanRejected`**: A one-element array `["inner"]` reads as `"inner"`, so the fallback does not fire.
  - `Json.optString(withValue(array("inner")), "k", "fb")` equals `"inner"` (`k` is a one-element array, unwrapped to its element)
- **`optString_theFallbackIsReturnedVerbatimIncludingNull`**: A `null` fallback on a missing key returns `null`.
  - `Json.optString(new JsonObject(), "k", null)` is null (key missing, fallback is null)
- **`theThreeStringEntryPointsDifferOnlyOnWhatTheMissAnswers`**: The combined spec of the two conveniences: `stringOrNull` and `stringOrEmpty` are `optString` with a fixed fallback, so the three agree on present and present-but-empty values, and each returns only its own fallback on every failure mode.
  - With `present = withString("value")`: `Json.optString(present, "k", "fb")`, `Json.stringOrNull(present, "k")` and `Json.stringOrEmpty(present, "k")` each equal `"value"`
  - With `empty = withString("")`: `Json.optString(empty, "k", "fb")`, `Json.stringOrNull(empty, "k")` and `Json.stringOrEmpty(empty, "k")` each equal `""`
  - For each `miss` in an empty object, an object with `k` set to JSON null, and an object with `k` set to an object: `Json.optString(miss, "k", "fb")` equals `"fb"`, `Json.stringOrNull(miss, "k")` is null, and `Json.stringOrEmpty(miss, "k")` equals `""`
  - With a null receiver: `Json.optString(null, "k", "fb")` equals `"fb"`, `Json.stringOrNull(null, "k")` is null, and `Json.stringOrEmpty(null, "k")` equals `""`
- **`optInt_readsANumber`**: A numeric `42` reads as 42.
  - `Json.optInt(withNumber(42), "k", -1)` equals 42 (`withNumber(n)` builds an object with `k` set to the number `n`)
- **`optInt_fallsBackOnAllThreeAxes`**: Missing key, JSON null, object, two-element array and null receiver all return the fallback of -1.
  - `Json.optInt(new JsonObject(), "k", -1)` equals -1 (missing)
  - `Json.optInt(withValue(JsonNull.INSTANCE), "k", -1)` equals -1 (JSON null)
  - `Json.optInt(withValue(new JsonObject()), "k", -1)` equals -1 (`k` is an object)
  - `Json.optInt(withValue(array("a", "b")), "k", -1)` equals -1 (`k` is a two-element array)
  - `Json.optInt(null, "k", -1)` equals -1 (null receiver)
- **`optInt_parsesANumericStringAndFallsBackOnAnUnparseableOne`**: The string `"42"` reads as 42, and `"not a number"` returns the fallback.
  - `Json.optInt(withString("42"), "k", -1)` equals 42
  - `Json.optInt(withString("not a number"), "k", -1)` equals -1
- **`optInt_truncatesADecimalTowardZeroRatherThanRejectingIt`**: `3.9` reads as 3 and `-3.9` reads as -3.
  - `Json.optInt(withNumber(3.9), "k", -1)` equals 3
  - `Json.optInt(withNumber(-3.9), "k", -1)` equals -3
- **`optInt_anOverflowingLiteralNarrowsRatherThanFallingBack`**: The long `4294967298` is narrowed to an int (2) and does not return the fallback.
  - `Json.optInt(withNumber(4_294_967_298L), "k", -1)` equals 2 (2^32 + 2, narrowed, not replaced by the fallback)
- **`optInt_aSingletonArrayIsUnwrappedToo`**: A one-element array `[7]` reads as 7.
  - `Json.optInt(withValue(array(7)), "k", -1)` equals 7 (`k` is a one-element array holding 7, unwrapped)
- **`isTrueAndIsFalse_answerOnlyForTheirOwnJsonBoolean`**: Each test answers for its own JSON boolean and not the other.
  - `isTrue` is true and `isFalse` false for `k: true`; `isFalse` is true and `isTrue` false for `k: false`.
- **`isTrueAndIsFalse_neverCoerceAndAnswerFalseForAnythingElse`**: Neither coerces, falls back or throws.
  - Both are false for a missing key, JSON null, the strings `"true"` and `"false"`, the numbers 1 and 0, an object value and a `null` receiver.

### `PlayerNamesTest`

Test: [`PlayerNamesTest.java`](../src/test/java/org/wynnvets/util/PlayerNamesTest.java) · Subject: [`PlayerNames`](../src/client/java/org/wynnvets/util/PlayerNames.java)

`PlayerNames.isUsername` says whether a text has the shape of a Minecraft username, so that a name from a server can go into a command.

- **`aUsernameIsThreeToSixteenLettersDigitsOrUnderscores`**: Names of 3 to 16 characters.
  - `isUsername` is true for `Bob`, `_akaPasta`, `Wenweia_16_chars` and `007`.
- **`nothingElseIsOne`**: Null, the empty string, a name too short or too long, one with a space, a hyphen, a line break or an accent, and a UUID.
  - `isUsername` is false for each.

### `TickDelaysTest`

Test: [`TickDelaysTest.java`](../src/test/java/org/wynnvets/util/TickDelaysTest.java) · Subject: [`TickDelays`](../src/client/java/org/wynnvets/util/TickDelays.java)

`TickDelays` schedules delayed work on the client thread through Wynntils' tick scheduler. The suite covers its two package-private seams that need no scheduler: `ticksFor`, which converts milliseconds to 50 ms ticks rounding up (floored at 0 and clamped to `Integer.MAX_VALUE`), and `guarded`, which wraps a body in a new task that runs it and swallows anything it throws. `runAfter` itself is not exercised because it calls `Managers.TickScheduler`.

- **`ticksFor_roundsUpToWholeTicks`**: 0 ms gives 0 ticks, 1, 49 and 50 ms give 1 tick, and 51 ms gives 2.
  - `TickDelays.ticksFor(ms)` equals the listed int for `ms` = `0` -> `0`, `1` -> `1`, `49` -> `1`, `50` -> `1`, `51` -> `2`. Argument is milliseconds, one tick per 50 ms.
- **`ticksFor_theCallersDelays`**: 2000, 3000 and 5000 ms give 40, 60 and 100 ticks.
  - `TickDelays.ticksFor(ms)` equals the listed int for `ms` = `2_000` -> `40`, `3_000` -> `60`, `5_000` -> `100`.
- **`ticksFor_negativeIsZero`**: -1 and `Long.MIN_VALUE` both give 0 ticks.
  - `TickDelays.ticksFor(ms)` equals `0` for `ms` = `-1` and `Long.MIN_VALUE`.
- **`ticksFor_hugeIsClamped`**: `Long.MAX_VALUE` gives `Integer.MAX_VALUE`.
  - `TickDelays.ticksFor(Long.MAX_VALUE)` equals `Integer.MAX_VALUE`.
- **`guarded_sameBodyAndLabel_neverEqual`**: Two `guarded` calls with the same label and body return different objects that are also not `equals`, so the scheduler never merges them.
  - `a` is not the same instance as `b`, where `a` and `b` are two `TickDelays.guarded("label", body)` calls with the same no-op `body`.
  - `a` does not equal `b`.
- **`guarded_runsTheBody`**: Running the guarded task executes the body exactly once.
  - `runs` equals `1` after `TickDelays.guarded("label", runs::incrementAndGet).run()`.
- **`guarded_swallowsRuntimeException`**: A body that throws `IllegalStateException` runs once and `run()` does not propagate the exception.
  - `task::run` does not throw, where `task` wraps a body that increments `runs` then throws `IllegalStateException("boom")`.
  - `runs` equals `1` after that run.
- **`guarded_swallowsError`**: A body that throws `AssertionError` runs once and `run()` does not propagate the error.
  - `task::run` does not throw, where `task` wraps a body that increments `runs` then throws `AssertionError("boom")`.
  - `runs` equals `1` after that run.

### `UuidsTest`

Test: [`UuidsTest.java`](../src/test/java/org/wynnvets/util/UuidsTest.java) · Subject: [`Uuids`](../src/client/java/org/wynnvets/util/Uuids.java)

`Uuids` is the mod's UUID helper: it parses dashed and undashed text, normalises to undashed lowercase, and converts to and from Minecraft's four-int array form and its `[I;a,b,c,d]` text spelling. The suite pins lenient, null-returning parsing (never throwing), the null-to-empty-string rule for `normalizeUndashed`, a `Locale.ROOT` fold, and a strict parser for the int-array text that accepts only the compact and the fully spaced spellings. Fixtures include Notch's UUID, a golden vector, and a sign-boundary vector that catches a dropped 32-bit mask; `net.minecraft.core.UUIDUtil` serves as an independent oracle in the last test.

- **`parse_null_returnsNull`**: `parse(null)` returns `null`.
  - `Uuids.parse(null)` is null
- **`parse_empty_returnsNull`**: `parse("")` returns `null`.
  - `Uuids.parse("")` is null
- **`parse_blankWhitespace_returnsNull`**: Whitespace-only strings (spaces, tab and newline) return `null`.
  - `Uuids.parse` is null for each of: a string of three spaces, and `"\t\n"` (tab then newline)
- **`parse_dashedUuid_parses`**: A dashed UUID string parses to the expected `UUID`.
  - `Uuids.parse(DASHED)` equals `EXPECTED` (`DASHED` is the dashed spelling of Notch's UUID, `069a79f4-44e9-4726-a5be-fca90e38aaf5`; `EXPECTED` is `UUID.fromString(DASHED)`)
- **`parse_undashedUuid_parses`**: A 32-character undashed string parses to the same `UUID`.
  - `Uuids.parse(UNDASHED)` equals `EXPECTED` (`UNDASHED` is the same UUID without dashes, `069a79f444e94726a5befca90e38aaf5`)
- **`parse_undashedUuid_trimsWhitespace`**: An undashed UUID with leading spaces and a trailing newline still parses.
  - `Uuids.parse` of `UNDASHED` with two leading spaces and a trailing newline equals `EXPECTED`
- **`parse_invalidHex_returnsNull`**: A 32-character string of "z" returns `null` instead of throwing.
  - `Uuids.parse` of 32 `z` characters is null (does not throw)
- **`parse_wrongLength_returnsNull`**: Hex strings of 12, 30 and 34 characters return `null`.
  - `Uuids.parse` is null for each undashed hex string of the wrong length: `"069a79f444e9"` (12 chars), `"069a79f444e94726a5befca90e38aa"` (30 chars), `"069a79f444e94726a5befca90e38aaf500"` (34 chars)
- **`normalizeUndashed_stripsDashesAndLowercases`**: An upper-case dashed UUID becomes 32 lower-case characters with no dashes, and an already-normalised one is unchanged.
  - `Uuids.normalizeUndashed("AAAAAAAA-BBBB-CCCC-DDDD-EEEEEEEEEEEE")` equals `"aaaaaaaabbbbccccddddeeeeeeeeeeee"`
  - `Uuids.normalizeUndashed("aaaaaaaabbbbccccddddeeeeeeeeeeee")` equals `"aaaaaaaabbbbccccddddeeeeeeeeeeee"` (an already-normalised value is unchanged)
- **`normalizeUndashed_nullBecomesEmptyStringNotNull`**: `normalizeUndashed(null)` returns the empty string.
  - `Uuids.normalizeUndashed(null)` equals `""`
- **`normalizeUndashed_lowercasesWithLocaleRoot`**: Under a Turkish default locale, "I-I" normalises to "ii", not to dotless-i characters.
  - With the default locale set to Turkish (`tr`), `Uuids.normalizeUndashed("I-I")` equals `"ii"` (not dotless i; the default locale is restored in `finally`)
- **`isUndashedLowercase_acceptsOnlyThirtyTwoLowercaseHexDigits`**: True only for the 32-character lower-case hex string; false for the dashed form, upper case, a 31-character string, non-hex and `null`.
  - `Uuids.isUndashedLowercase(UNDASHED)` is true
  - `Uuids.isUndashedLowercase(DASHED)` is false
  - `Uuids.isUndashedLowercase(UNDASHED.toUpperCase(Locale.ROOT))` is false
  - `Uuids.isUndashedLowercase(UNDASHED.substring(1))` is false (31 characters)
  - `Uuids.isUndashedLowercase` of 32 `z` characters is false
  - `Uuids.isUndashedLowercase(null)` is false
- **`toUndashed_dropsTheDashes`**: `toUndashed` of the expected `UUID` equals the undashed string.
  - `Uuids.toUndashed(EXPECTED)` equals `UNDASHED`
- **`intArray_goldenVector_bothDirections`**: For a UUID with all-non-zero ints, `fromIntArray`, `toIntArray`, `toIntArrayString`, `parseIntArray` and `toUndashed` all agree with the fixed golden values.
  - `Uuids.fromIntArray(GOLDEN_INTS)` equals `GOLDEN` (`GOLDEN` is `085d0e58-29d4-44aa-8379-92a4568a59d6`; `GOLDEN_INTS` is `{140316248, 701777066, -2089184604, 1451907542}`)
  - `Uuids.toIntArray(GOLDEN)` equals `GOLDEN_INTS` element for element
  - `Uuids.toIntArrayString(GOLDEN)` equals `GOLDEN_SNBT` (`"[I;140316248,701777066,-2089184604,1451907542]"`)
  - `Uuids.parseIntArray(GOLDEN_SNBT)` equals `GOLDEN`
  - `Uuids.toUndashed(GOLDEN)` equals `"085d0e5829d444aa837992a4568a59d6"`
- **`intArray_signBoundaryVector_keepsTheLowWords`**: A UUID whose low words are negative under a high word that is not -1 converts to and from the int array and the `[I;0,-2147483648,0,-2147483648]` string correctly.
  - `Uuids.fromIntArray(SIGN_INTS)` equals `SIGN` (`SIGN` is `00000000-8000-0000-0000-000080000000`; `SIGN_INTS` is `{0, -2147483648, 0, -2147483648}`)
  - `Uuids.toIntArray(SIGN)` equals `SIGN_INTS` element for element
  - `Uuids.toIntArrayString(SIGN)` equals `"[I;0,-2147483648,0,-2147483648]"`
- **`intArray_roundTrips`**: For five UUIDs, including all-zero and all-ones, array and string conversions both round-trip.
  - For each `u` in `new UUID(0L, 0L)`, `new UUID(-1L, -1L)`, `SIGN`, `GOLDEN`, `EXPECTED`: `Uuids.fromIntArray(Uuids.toIntArray(u))` equals `u`, and `Uuids.parseIntArray(Uuids.toIntArrayString(u))` equals `u`
- **`intArray_nullAndLengthRules`**: `fromIntArray` returns `null` for `null` and for arrays of length 3 and 5; `toIntArray` and `toIntArrayString` return `null` for `null`.
  - `Uuids.fromIntArray(null)` is null
  - `Uuids.fromIntArray(new int[3])` is null
  - `Uuids.fromIntArray(new int[5])` is null
  - `Uuids.toIntArray(null)` is null
  - `Uuids.toIntArrayString(null)` is null
- **`parseIntArray_acceptsBothMinecraftSpellings`**: Accepts the compact and the `[I; a, b, c, d]` spellings, surrounding whitespace, and zero-padded numbers like 00000000001.
  - `Uuids.parseIntArray(GOLDEN_SNBT)` equals `GOLDEN` (no spaces after the commas)
  - `Uuids.parseIntArray("[I; 140316248, 701777066, -2089184604, 1451907542]")` equals `GOLDEN` (spaces after `I;` and after each comma)
  - `Uuids.parseIntArray` of `GOLDEN_SNBT` with two leading spaces and a trailing newline equals `GOLDEN`
  - `Uuids.parseIntArray("[I;00000000001,0,-00000000001,0]")` equals `Uuids.fromIntArray(new int[] {1, 0, -1, 0})` (leading zeros accepted)
- **`parseIntArray_rejectsEverythingElse`**: `null`, blank, wrong marker, wrong element count, missing brackets, empty or sign-only elements, a plus sign, mixed or odd spacing, trailing commas, out-of-range values, a non-ASCII digit and a dashed UUID all return `null`.
  - For each `bad` in a list of 25 inputs, `Uuids.parseIntArray(bad)` is null. The inputs are: `null`, `""`, three spaces, `"junk"`, lowercase tag `"[i;1,2,3,4]"`, wrong tag `"[L;1,2,3,4]"`, 3 or 5 elements, missing `]`, missing `[`, an empty element (`"[I;1,,3,4]"`), a bare `-`, a leading `+`, misplaced or extra spaces (`"[I;  1,2,3,4]"`, `"[I;1 ,2,3,4]"`, `"[I; 1,2,3,4]"`, `"[I;1, 2,3,4]"`, `"[I; 1, 2,3, 4]"`), a trailing comma (`"[I;1,2,3,4,]"`, `"[I; 1, 2, 3, 4, ]"`), out-of-int-range values (`2147483648`, `-2147483649`, `99999999999`), a non-ASCII digit U+0661 (`"[I;" + U+0661 + ",2,3,4]"`), and `DASHED`
- **`parseAny_readsEverySpelling`**: `parseAny` reads dashed, undashed, compact int-array and spaced int-array text, and returns `null` for "junk" and `null`.
  - `Uuids.parseAny(DASHED)` equals `EXPECTED`
  - `Uuids.parseAny(UNDASHED)` equals `EXPECTED`
  - `Uuids.parseAny(GOLDEN_SNBT)` equals `GOLDEN`
  - `Uuids.parseAny("[I; 140316248, 701777066, -2089184604, 1451907542]")` equals `GOLDEN`
  - `Uuids.parseAny("junk")` is null
  - `Uuids.parseAny(null)` is null
- **`intArray_agreesWithMinecraftsUuidUtil`**: For five UUIDs, `Uuids.toIntArray` and `fromIntArray` match `UUIDUtil.uuidToIntArray` and `uuidFromIntArray` in both directions.
  - For each `u` in `new UUID(0L, 0L)`, `new UUID(-1L, -1L)`, `SIGN`, `GOLDEN`, `EXPECTED`: `UUIDUtil.uuidFromIntArray(Uuids.toIntArray(u))` equals `u`; `Uuids.fromIntArray(UUIDUtil.uuidToIntArray(u))` equals `u`; and `Uuids.toIntArray(u)` equals `UUIDUtil.uuidToIntArray(u)` element for element
