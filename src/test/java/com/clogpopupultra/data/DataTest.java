package com.clogpopupultra.data;

import com.clogpopupultra.ClogPopupUltraConfig;
import com.clogpopupultra.RarityTier;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DataTest
{
	private static final int[] RATES = {50, 500, 2000, 8000};
	private static final long[] VALUES = {100_000, 1_000_000, 10_000_000, 100_000_000};

	@Test
	public void luckMath()
	{
		assertEquals(1 - Math.pow(1 - 1 / 512.0, 512), LuckMath.chanceWithin(1 / 512.0, 512), 1e-9);
		assertEquals(0, LuckMath.chanceWithin(0.01, 0), 0);
		assertEquals(1, LuckMath.chanceWithin(1, 5), 0);
		// Tiny chances keep precision.
		assertEquals(1 - Math.pow(1 - 1e-6, 3), LuckMath.chanceWithin(1e-6, 3), 1e-15);
		assertEquals("1/512", LuckMath.formatRate(1 / 512.0));
		assertEquals("1/5,000", LuckMath.formatRate(1 / 5000.0));
		assertEquals("1/12.5", LuckMath.formatRate(0.08));
		// An Ancestral robe top at 170,000 points: whole, but a small fixed rate like Vial of blood's keeps its decimal.
		assertEquals("1/77", LuckMath.formatRaidRate(RaidRates.estimate("Ancient chest#Normal Mode", 4 / 60.0, 169_200, 900_000, 0).getChance()));
		assertEquals("1/5.3", LuckMath.formatRaidRate(1 / 5.349));
		assertEquals("1/5,000", LuckMath.formatRaidRate(1 / 5000.0));
		assertEquals("Spooned!", LuckMath.verdict(1 / 512.0, 60));
		assertEquals("On rate", LuckMath.verdict(1 / 512.0, 512));
		// Lucky before the rate, dry after it: 207 kills at 1/250 is lucky though 56% of players would have it.
		assertEquals("Lucky", LuckMath.verdict(1 / 250.0, 207));
		assertTrue(LuckMath.lucky(1 / 250.0, 207));
		assertEquals("Dry", LuckMath.verdict(1 / 512.0, 600));
		assertEquals("Very dry", LuckMath.verdict(1 / 512.0, 2000));
	}

	@Test
	public void tiers()
	{
		final ClogPopupUltraConfig.RarityBasis rate = ClogPopupUltraConfig.RarityBasis.DROP_RATE;
		assertEquals(RarityTier.PET, TierRules.tier(rate, true, 1 / 3000.0, 0, RATES, VALUES));
		assertEquals(RarityTier.COMMON, TierRules.tier(rate, false, 1 / 10.0, 0, RATES, VALUES));
		assertEquals(RarityTier.UNCOMMON, TierRules.tier(rate, false, 1 / 50.0, 0, RATES, VALUES));
		assertEquals(RarityTier.RARE, TierRules.tier(rate, false, 1 / 512.0, 0, RATES, VALUES));
		assertEquals(RarityTier.VERY_RARE, TierRules.tier(rate, false, 1 / 5000.0, 0, RATES, VALUES));
		assertEquals(RarityTier.LEGENDARY, TierRules.tier(rate, false, 1 / 10000.0, 0, RATES, VALUES));
		// No rate: value decides.
		assertEquals(RarityTier.VERY_RARE, TierRules.tier(rate, false, Double.NaN, 32_000_000, RATES, VALUES));
		assertEquals(RarityTier.LEGENDARY,
			TierRules.tier(ClogPopupUltraConfig.RarityBasis.RARER_OF_BOTH, false, 1 / 10.0, 1_400_000_000L, RATES, VALUES));
		assertEquals(RarityTier.COMMON,
			TierRules.tier(ClogPopupUltraConfig.RarityBasis.VALUE, false, 1 / 10000.0, 5, RATES, VALUES));
		// Thresholds typed out of order still give sensible tiers.
		assertEquals(RarityTier.RARE, TierRules.tier(rate, false, 1 / 600.0, 0, new int[]{8000, 500, 2000, 50}, VALUES));
	}

	@Test
	public void valueFirstTiers()
	{
		final ClogPopupUltraConfig.RarityBasis b = ClogPopupUltraConfig.RarityBasis.VALUE_FIRST;
		final int[] rates = {100, 250, 600, 1500};
		// A GE price decides, however rare the drop: a cheap clue item stays common.
		assertEquals(RarityTier.COMMON, TierRules.tier(b, false, 1 / 5000.0, 20_000, true, rates, VALUES));
		assertEquals(RarityTier.LEGENDARY, TierRules.tier(b, false, 1 / 800.0, 1_400_000_000L, true, rates, VALUES));
		// No GE price (an alch value only): the drop rate decides.
		assertEquals(RarityTier.LEGENDARY, TierRules.tier(b, false, 1 / 3000.0, 6_000, false, rates, VALUES));
		assertEquals(RarityTier.COMMON, TierRules.tier(b, false, 1, 6_000, false, rates, VALUES));
		// Neither a GE price nor a rate: the alch value.
		assertEquals(RarityTier.UNCOMMON, TierRules.tier(b, false, Double.NaN, 150_000, false, rates, VALUES));
	}

	@Test
	public void killCounts()
	{
		final KillCounts k = new KillCounts();
		assertNotNull(k.onChat("Your Zulrah kill count is: <col=ff0000>1,234</col>.", 1000));
		assertEquals(1234, k.forPage("Zulrah", 2000, 60_000).getCount());
		assertEquals("Zulrah kills", k.getLast().getLabel());
		assertNull(k.forPage("Zulrah", 1_000 + KillCounts.PAGE_MAX_AGE + 1, 60_000));

		k.onChat("Your Callisto kill count is: 77.", 3000);
		assertEquals(77, k.forPage("Callisto and Artio", 3500, 60_000).getCount());

		k.onChat("Your completed Chambers of Xeric count is: 47.", 4000);
		assertEquals(47, k.forPage("Chambers of Xeric", 4100, 60_000).getCount());
		assertEquals("Chambers of Xeric completions", k.getLast().getLabel());

		k.onChat("You have completed 295 hard Treasure Trails.", 5000);
		assertEquals(295, k.forPage("Hard Treasure Trails", 5100, 60_000).getCount());

		k.onChat("Your Barrows chest count is: 812.", 6000);
		assertEquals(812, k.forPage("Barrows Chests", 6100, 60_000).getCount());

		// Session tally keeps the first count seen.
		k.onChat("Your Zulrah kill count is: 1,260.", 7000);
		assertEquals(1234, k.session("Zulrah").getFirstCount());
		assertNull(k.onChat("You feel refreshed.", 8000));

		// The Colosseum counts Sol Heredit kills, and its chest is claimed minutes later.
		k.onChat("Your Sol Heredit kill count is: <col=ff0000>14</col>.", 10_000);
		assertEquals(14, k.forPage("Fortis Colosseum", 10_000 + 5 * 60_000, 60_000).getCount());
		assertEquals("Sol Heredit kills", k.forPage("Fortis Colosseum", 20_000, 60_000).getLabel());
	}

	@Test
	public void dropRates()
	{
		final Map<String, List<DropRates.Rate>> m = new HashMap<>();
		m.put("dragon pickaxe", Arrays.asList(new DropRates.Rate("Callisto", 1 / 256.0), new DropRates.Rate("Artio", 1 / 358.0),
			new DropRates.Rate("King Black Dragon", 1 / 1000.0)));
		m.put("pet snakeling", Collections.singletonList(new DropRates.Rate("Zulrah", 1 / 4000.0)));
		m.put("twisted bow", Collections.singletonList(new DropRates.Rate("Ancient chest#Normal Mode", 2 / 60.0)));
		final DropRates r = new DropRates(m);
		assertEquals(1 / 4000.0, r.find("Pet snakeling", "Zulrah", null).getChance(), 0);
		assertEquals("Artio", r.find("Dragon pickaxe", "Callisto and Artio", "Artio").getSource());
		assertEquals("King Black Dragon", r.find("Dragon pickaxe", "King Black Dragon", null).getSource());
		// Several sources and no hint: no guess.
		assertNull(r.find("Dragon pickaxe", "Miscellaneous", null));
		// Raid chests give a share of purples, flagged as conditional.
		assertTrue(r.find("Twisted bow", "Chambers of Xeric", "Chambers of Xeric").isConditional());
	}

	@Test
	public void raidEstimates()
	{
		// CoX: 2/60 of purples at 30,000 points (3.46% purple).
		final RaidRates.Estimate cox = RaidRates.estimate("Ancient chest#Normal Mode", 2 / 60.0, 0, 0, 0);
		assertEquals(2 / 60.0 * 30_000 / 867_600, cox.getChance(), 1e-12);
		assertTrue(cox.getNote().contains("typical"));
		assertEquals(2 / 60.0 * 60_000 / 867_600, RaidRates.estimate("Ancient chest", 2 / 60.0, 60_000, 0, 0).getChance(), 1e-12);
		// ToB: team purple 1/9.1 over four players.
		assertEquals(1 / 19.0 / 9.1 / 4, RaidRates.estimate("Monumental chest#Normal Mode", 1 / 19.0, 0, 0, 0).getChance(), 1e-12);
		// ToA: 20,000 points at level 300 is 20,000 / 4,500 = 4.44% purple; capped at 55%.
		assertEquals(20_000 / 4_500.0 / 100, RaidRates.toaPurple(300, 20_000), 1e-12);
		assertEquals(0.55, RaidRates.toaPurple(600, 2_000_000), 1e-12);
		assertNull(RaidRates.estimate("Zulrah", 0.01, 0, 0, 0));
	}

	@Test
	public void chambersRollsTheTeamsPointsAndSharesByYours()
	{
		// A player's Twisted bow: 190,000 of the team's 900,000 points. The first 570,000 roll at 65.7%, the rest at 38%.
		final RaidRates.Estimate bow = RaidRates.estimate("Ancient chest#Normal Mode", 2 / 60.0, 190_000, 900_000, 0);
		assertEquals("1/137", LuckMath.formatRate(bow.getChance()));
		assertEquals("190k points", bow.getOdds().getAt());
		assertTrue(bow.getOdds().isExact());
		assertEquals(Arrays.asList("Team purple: 78.7% at 900,000 points", "Your share: 21.1% (190,000 points)", "This item: 1/30 of purples"),
			bow.getOdds().getDetails());
		assertEquals("Luck assumes 190,000 points every raid", bow.getOdds().getAssumption());
		// Alone, or the team's points not known: all of it is yours.
		final RaidRates.Estimate solo = RaidRates.estimate("Ancient chest#Normal Mode", 2 / 60.0, 30_000, 30_000, 0);
		assertEquals(2 / 60.0 * 30_000 / 867_600, solo.getChance(), 1e-12);
		assertEquals("Purple: 3.5% at 30,000 points", solo.getOdds().getDetails().get(0));
		assertEquals("Your purple: 3.5% at 30,000 points",
			RaidRates.estimate("Ancient chest#Normal Mode", 2 / 60.0, 30_000, 0, 0).getOdds().getDetails().get(0));
		// Points never read: a typical raid, and only an estimate.
		assertFalse(RaidRates.estimate("Ancient chest", 2 / 60.0, 0, 0, 0).getOdds().isExact());
		// Six purples at most.
		assertEquals(RaidRates.coxChance(3_420_000, 3_420_000, 1), RaidRates.coxChance(9_000_000, 9_000_000, 1), 1e-12);

		final RaidRates.Estimate toa = RaidRates.estimate("Chest (Tombs of Amascut)", 1 / 24.0, 0, 0, 450);
		assertEquals("level 450", toa.getOdds().getAt());
		assertFalse(toa.getOdds().isExact());
		// Theatre of Blood uses the same estimate for every raid.
		assertNull(RaidRates.estimate("Monumental chest#Normal Mode", 1 / 19.0, 0, 0, 0).getOdds());

		assertEquals("950", RaidRates.shortNumber(950));
		assertEquals("31k", RaidRates.shortNumber(31_200));
		assertEquals("1.0m", RaidRates.shortNumber(999_900));
	}

	@Test
	public void challengeModeHasItsOwnShares()
	{
		final Map<String, List<DropRates.Rate>> m = new HashMap<>();
		m.put("twisted bow", Arrays.asList(new DropRates.Rate("Ancient chest#Challenge Mode", 2 / 56.0),
			new DropRates.Rate("Ancient chest#Normal Mode", 2 / 60.0)));
		final DropRates r = new DropRates(m);
		assertEquals(2 / 56.0, r.find("Twisted bow", "Chambers of Xeric", "Chambers of Xeric Challenge Mode").getChance(), 0);
		assertEquals(2 / 60.0, r.find("Twisted bow", "Chambers of Xeric", "Chambers of Xeric").getChance(), 0);
		assertEquals(2 / 60.0, r.find("Twisted bow", "Chambers of Xeric", null).getChance(), 0);
	}

	@Test
	public void aRaidTripStartsWhenTheRaidDid()
	{
		final long end = 100_000_000;
		final KillCounts cox = new KillCounts();
		cox.onChat("<col=ef20ff>Congratulations - your raid is complete!</col><br>Team size: <col=ff0000>24+ players</col> "
			+ "Duration:</col> <col=ff0000>1:16:04.80</col> (new personal best)</col>", end);
		cox.onChat("Your completed Chambers of Xeric count is: <col=ff0000>8</col>.", end);
		assertTrue(cox.session("Chambers of Xeric").isStartKnown());
		assertEquals(end - 4_564_000, cox.session("Chambers of Xeric").getFirstMillis());
		// The next raid doesn't move it.
		cox.onChat("Congratulations - your raid is complete!<br>Team size: 3 players Duration: 30:00 Personal best: 29:00", end + 3_000_000);
		cox.onChat("Your completed Chambers of Xeric count is: 9.", end + 3_000_000);
		assertEquals(end - 4_564_000, cox.session("Chambers of Xeric").getFirstMillis());

		// Two times, the total being the longer one, and the count in between.
		final KillCounts toa = new KillCounts();
		toa.onChat("Tombs of Amascut: Expert Mode challenge completion time: <col=ff0000>21:40</col>. Personal best: 20:00", end);
		toa.onChat("Your completed Tombs of Amascut: Expert Mode count is: <col=ff0000>12</col>.", end);
		toa.onChat("Tombs of Amascut: Expert Mode total completion time: <col=ff0000>25:30</col>. Personal best: 24:00", end + 600);
		assertEquals(end - 1_530_000, toa.getLast() == null ? 0 : toa.session("Tombs of Amascut: Expert Mode").getFirstMillis());

		// No time seen, an old one, or not a raid: the first one only tells when it ended.
		final KillCounts other = new KillCounts();
		other.onChat("Your completed Theatre of Blood count is: 3.", end);
		assertFalse(other.session("Theatre of Blood").isStartKnown());
		other.onChat("Theatre of Blood total completion time: 20:19", end + 60_000);
		assertFalse(other.session("Theatre of Blood").isStartKnown());
		other.onChat("Your Zulrah kill count is: 50.", end + 61_000);
		assertFalse(other.session("Zulrah").isStartKnown());
	}

	@Test
	public void slotCountersIncludeTheNewSlot()
	{
		final SlotCounter c = new SlotCounter();
		c.added(1000);
		assertEquals("not loaded yet", -1, c.count(1000));
		c.read(0, 0, 1000);
		assertEquals(-1, c.count(1000));
		c.read(299, 1738, 2000);
		// Announced first, counted later.
		c.added(3000);
		assertEquals(300, c.count(3000));
		c.read(300, 1738, 4000);
		assertEquals(300, c.count(4000));
		// Counted first, announced later.
		c.read(301, 1738, 5000);
		c.added(5000);
		assertEquals(301, c.count(5000));
		// Two of one kill, both counted before the second is announced.
		c.added(6000);
		assertEquals(302, c.count(6000));
		c.read(303, 1738, 7000);
		assertEquals(302, c.count(7000));
		c.added(14_000);
		assertEquals(303, c.count(14_000));
		// Counted without ever being announced: it isn't taken for the next slot later on.
		c.read(304, 1738, 20_000);
		final long later = 20_000 + SlotCounter.ANNOUNCED_WITHIN + 1;
		c.added(later);
		assertEquals(305, c.count(later));
		// The very first slot.
		final SlotCounter fresh = new SlotCounter();
		fresh.read(0, 84, 1000);
		fresh.added(1000);
		assertEquals(1, fresh.count(1000));
		assertEquals(84, fresh.getTotal());
	}

	@Test
	public void whichPageTheLogShows()
	{
		final ClogIndex i = new ClogIndex(Arrays.asList(
			new ClogIndex.Page(1, "Raids", "Chambers of Xeric", Arrays.asList(10, 11, 12)),
			new ClogIndex.Page(2, "Other", "All Pets", Arrays.asList(10, 20)),
			new ClogIndex.Page(3, "Raids", "Theatre of Blood", Arrays.asList(30, 12))), id -> "Item " + id);
		assertEquals(1, i.onlyPageWith(Arrays.asList(10, 11)).getStructId());
		assertNull("on two pages", i.onlyPageWith(Collections.singletonList(10)));
		assertNull("the search lists every page", i.onlyPageWith(Arrays.asList(10, 11, 20, 30)));
		assertNull(i.onlyPageWith(Collections.emptyList()));
		assertEquals(new java.util.HashSet<>(Arrays.asList(10, 11, 12, 30)), i.tabItems("raids"));
	}

	@Test
	public void clueTiersAndSources()
	{
		final Map<String, List<DropRates.Rate>> m = new HashMap<>();
		m.put("3rd age range legs", Arrays.asList(new DropRates.Rate("The Mimic#Master", 1.9e-4),
			new DropRates.Rate("Reward casket (hard)", 4.7e-6), new DropRates.Rate("Reward casket (elite)", 4.0e-6)));
		final DropRates r = new DropRates(m);
		assertEquals("Reward casket (hard)", r.find("3rd age range legs", "Hard Treasure Trails (Rare)", null).getSource());
		assertEquals("Reward casket (elite)", r.find("3rd age range legs", "Shared Treasure Trail Rewards", "Elite clues").getSource());
		assertEquals("Hard casket", DropRates.displaySource("Reward casket (hard)"));
		assertEquals("The Mimic", DropRates.displaySource("The Mimic#Master"));
	}

	@Test
	public void bundledRatesLoad()
	{
		final DropRates r = DropRates.load(new Gson());
		assertTrue(r.size() > 1000);
		assertEquals(1 / 4000.0, r.find("Pet snakeling", "Zulrah", null).getChance(), 1e-9);

		// The Colosseum chest rolls after every wave from 4 to 12: a full run is about 1/24, not wave 12's 1/64.
		final DropRates.Rate cuirass = r.find("Sunfire fanatic cuirass", "Fortis Colosseum", "Sol Heredit");
		assertEquals(12, cuirass.getWaves());
		assertEquals(0.0409, cuirass.getChance(), 0.0005);
		assertEquals("Fortis Colosseum", DropRates.displaySource(cuirass.getSource()));
		// Onyx is on both pages; each page keeps its own source.
		assertEquals(0, r.find("Uncut onyx", "Zulrah", null).getWaves());
		assertEquals(12, r.find("Uncut onyx", "Fortis Colosseum", null).getWaves());
	}

	@Test
	public void genericYamaContractDoesNotOverrideTheBaseRate()
	{
		final DropRates rates = DropRates.load(new Gson());
		final KillCounts counts = new KillCounts();
		counts.onChat("Your Yama kill count is: <col=ff0000>218</col>.", 1000);
		final String source = counts.forPage("Yama", 2000, 60_000).getName();

		for (String item : Arrays.asList("Oathplate helm", "Oathplate chest", "Oathplate legs"))
		{
			assertEquals("1/600", LuckMath.formatRate(rates.find(item, "Yama", source).getChance()));
			assertEquals("1/600", LuckMath.formatRate(rates.find(item, "Yama", "Yama Contract").getChance()));
			assertEquals("1/600", LuckMath.formatRate(rates.find(item, "Yama", null).getChance()));
			assertNull(rates.range(item));
		}
		assertEquals("1/300", LuckMath.formatRate(rates.find("Soulflame horn", "Yama", source).getChance()));
		assertEquals("1/2,500", LuckMath.formatRate(rates.find("Yami", "Yama", source).getChance()));
	}

	@Test
	public void variantRates()
	{
		final DropRates r = DropRates.load(new Gson());
		// Phosani's shares The Nightmare's log page but drops at its own rates.
		assertEquals(1 / 700.0, r.find("Inquisitor's plateskirt", "The Nightmare", "Phosani's Nightmare").getChance(), 1e-8);
		assertEquals("Phosani's Nightmare", r.find("Inquisitor's plateskirt", "The Nightmare", "Phosani's Nightmare").getSource());
		// The team fight's count says "Nightmare"; its loot comes from "The Nightmare".
		assertEquals(1 / 420.0, r.find("Inquisitor's plateskirt", "The Nightmare", "Nightmare").getChance(), 1e-8);
		assertEquals(1 / 420.0, r.find("Inquisitor's plateskirt", "The Nightmare", "The Nightmare").getChance(), 1e-8);
		assertEquals(1 / 420.0, r.find("Inquisitor's plateskirt", "The Nightmare", null).getChance(), 1e-8);
		assertEquals(1 / 4000.0, r.find("Jar of dreams", "The Nightmare", "Phosani's Nightmare").getChance(), 1e-8);
		assertEquals(1 / 1900.0, r.find("Jar of dreams", "The Nightmare", "Nightmare").getChance(), 1e-8);

		// The Gauntlet's chest lists both modes: the count names the one played.
		final KillCounts g = new KillCounts();
		g.onChat("Your Gauntlet completion count is: <col=ff0000>40</col>.", 1000);
		final KillCounts.Count regular = g.forPage("The Gauntlet", 2000, 60_000);
		assertEquals(1 / 120.0, r.find("Crystal armour seed", "The Gauntlet", regular.getName()).getChance(), 1e-6);
		assertEquals(1 / 2000.0, r.find("Youngllef", "The Gauntlet", regular.getName()).getChance(), 1e-8);
		g.onChat("Your Corrupted Gauntlet completion count is: <col=ff0000>12</col>.", 3000);
		final KillCounts.Count corrupted = g.forPage("The Gauntlet", 4000, 60_000);
		assertEquals(12, corrupted.getCount());
		assertEquals(1 / 50.0, r.find("Crystal armour seed", "The Gauntlet", corrupted.getName()).getChance(), 1e-6);
		assertEquals(1 / 800.0, r.find("Youngllef", "The Gauntlet", corrupted.getName()).getChance(), 1e-8);
		assertEquals("The Gauntlet (Corrupted Gauntlet)", KillCounts.slotKey("The Gauntlet", corrupted));
		// A medium casket is the usual one, not Entrana's.
		assertEquals(1 / 341.0, r.find("Gnomish firelighter", "Medium Treasure Trails", null).getChance(), 1e-5);
		assertEquals(1 / 341.0, r.find("Gnomish firelighter", "Medium Treasure Trails", "Medium clues").getChance(), 1e-5);
		// Per-wave variants still combine over the run.
		assertEquals(12, r.find("Sunfire fanatic cuirass", "Fortis Colosseum", "Sol Heredit").getWaves());

		final KillCounts k = new KillCounts();
		k.onChat("Your Phosani's Nightmare kill count is: <col=ff0000>213</col>.", 1000);
		final KillCounts.Count pn = k.forPage("The Nightmare", 2000, 60_000);
		assertEquals(213, pn.getCount());
		assertEquals("Phosani's Nightmare kills", pn.getLabel());
		// Its last-slot count is kept apart from the team fight's, which counts on its own.
		assertEquals("The Nightmare (Phosani's Nightmare)", KillCounts.slotKey("The Nightmare", pn));
		k.onChat("Your Nightmare kill count is: <col=ff0000>58</col>.", 3000);
		assertEquals("The Nightmare", KillCounts.slotKey("The Nightmare", k.forPage("The Nightmare", 4000, 60_000)));
		assertEquals("Zulrah", KillCounts.slotKey("Zulrah", k.onChat("Your Zulrah kill count is: 5.", 5000)));
		assertEquals("Callisto and Artio", KillCounts.slotKey("Callisto and Artio", k.onChat("Your Callisto kill count is: 5.", 6000)));
		assertEquals("Hard Treasure Trails (Rare)",
			KillCounts.slotKey("Hard Treasure Trails (Rare)", k.onChat("You have completed 9 hard Treasure Trails.", 7000)));
	}

	@Test
	public void slayerDropsByMonster()
	{
		final DropRates r = DropRates.load(new Gson());
		// Two monsters drop it and the Slayer page names neither: no single rate, but a range.
		assertNull(r.find("Necklace of fangs", "Slayer", null));
		final double[] range = r.range("Necklace of fangs");
		assertEquals(1 / 129.0, range[0], 1e-4);
		assertEquals(1 / 43.0, range[1], 1e-4);
		// The monster whose loot came picks its own rate; "Turoth" must not match "Spiked Turoth".
		assertEquals("Spiked Turoth", r.find("Necklace of fangs", "Slayer", "Spiked Turoth").getSource());
		assertEquals("Turoth", r.find("Necklace of fangs", "Slayer", "Turoth").getSource());
		assertNull(r.range("Pet snakeling"));

		// Only raid purples are a share of the purple roll; the rest are plain chances per completion.
		final DropRates.Rate kit = r.find("Sanguine ornament kit", "Theatre of Blood", "Theatre of Blood");
		assertTrue(kit.isRaid() && !kit.isConditional());
		assertEquals(1 / 150.0, kit.getChance(), 1e-6);
		assertTrue(!r.find("Lil' zik", "Theatre of Blood", null).isConditional());
		assertTrue(r.find("Scythe of vitur (uncharged)", "Theatre of Blood", null).isConditional());
		assertTrue(r.find("Tumeken's shadow (uncharged)", "Tombs of Amascut", null).isConditional());
		assertTrue(r.find("Olmlet", "Chambers of Xeric", null).isConditional());
		assertTrue(!r.find("Thread of Elidinis", "Tombs of Amascut", null).isConditional());
		// Mystery boxes and the Sandwich lady: a range.
		assertEquals(1 / 448.0, r.range("Stale baguette")[0], 1e-5);
		// Logged as the uncharged item, listed on the wiki as the charged one: a range by Pyramid Plunder room.
		assertNull(r.find("Pharaoh's sceptre (uncharged)", "Miscellaneous", null));
		assertEquals(1 / 4200.0, r.range("Pharaoh's sceptre (uncharged)")[0], 1e-6);
		assertEquals(1 / 650.0, r.range("Pharaoh's sceptre (uncharged)")[1], 1e-6);
		assertEquals(1 / 16.0, r.find("Giantsoul amulet (uncharged)", "Royal Titans", "Royal Titans").getChance(), 1e-6);
		// Sailing relics: per salvage sorted, with no kill count around.
		assertEquals(1 / 3000.0, r.find("Rusty coin", "Sea Treasures", null).getChance(), 1e-7);
		assertEquals("Plundered salvage", r.find("Rusty coin", "Sea Treasures", null).getSource());
		// Sea monsters, by the names their bodies have in game.
		assertEquals(1 / 350.0, r.find("Bottled storm", "Sailing Miscellaneous", "Vampyre kraken").getChance(), 1e-6);
		assertEquals(1 / 500.0, r.find("Bottled storm", "Sailing Miscellaneous", "Armoured kraken").getChance(), 1e-6);
		assertEquals(1 / 200.0, r.find("Dragon metal sheet", "Sailing Miscellaneous", "Orca").getChance(), 1e-6);
		assertEquals(1 / 20.0, r.find("Ray barbs", "Sailing Miscellaneous", "Manta ray").getChance(), 1e-6);
		assertNull(r.find("Bottled storm", "Sailing Miscellaneous", null));
		// What one roll is at sea.
		assertEquals("salvage", r.find("Sailors' amulet (inert)", "Sea Treasures", "Small salvage").seaUnit());
		assertEquals(1 / 2000.0, r.find("Sailors' amulet (inert)", "Sea Treasures", "Small salvage").getChance(), 1e-6);
		assertEquals("port task", r.find("Shark paint", "Boat Paints", null).seaUnit());
		assertEquals("trial", r.find("Barracuda paint", "Boat Paints", "Gwenith Glide").seaUnit());
		assertEquals("chest", r.find("Fremennik sail fabric", "Prison of R\u00e6un", null).seaUnit());
		assertNull(r.find("Bottled storm", "Sailing Miscellaneous", "Vampyre kraken").seaUnit());
		// Rolled several times per game: no luck against the game count.
		assertEquals("permit", r.find("Tiny tempor", "Tempoross", "Tempoross").rollUnit());
		assertEquals("roll", r.find("Phoenix", "Wintertodt", "Wintertodt").rollUnit());
		assertNull(r.find("Pet snakeling", "Zulrah", "Zulrah").rollUnit());

		final KillCounts k = new KillCounts();
		k.onLoot("Turoth", 1_000);
		k.onLoot("Turoth", 61_000);
		assertEquals(2, k.lastLoot(62_000, 10_000).getKills());
		assertEquals(1_000, k.lastLoot(62_000, 10_000).getFirstMillis());
		assertNull(k.lastLoot(90_000, 10_000));
		k.onChat("You sort through the <col=ff0000>martial</col> salvage and find something.", 100_000);
		assertEquals("Martial salvage", k.lastLoot(101_000, 10_000).getName());
		assertEquals("no kill", 0, k.lastLoot(101_000, 10_000).getKills());
	}

	@Test
	public void indexLookups()
	{
		final ClogIndex idx = new ClogIndex(Arrays.asList(
			new ClogIndex.Page(1, "Bosses", "Zulrah", Arrays.asList(12921, 12922, 13200)),
			new ClogIndex.Page(2, "Other", "All Pets", Collections.singletonList(12921))),
			id -> id == 12921 ? "Pet snakeling" : id == 12922 ? "Tanzanite fang" : "Tanzanite mutagen");
		assertEquals(Collections.singletonList(12922), idx.idsForName("tanzanite FANG"));
		assertTrue(idx.isPet(12921));
		assertEquals("Zulrah", idx.bestPage(12921, null).getName());
		assertEquals("Zulrah", idx.bestPage(12921, "Zulrah").getName());
		assertEquals(3, idx.itemCount());
	}

	@Test
	public void doomUniquesByDelveLevel()
	{
		// The wiki's cumulative chances: Eye of Ayak ~1/148 by delve 8, Mokhaiotl cloth ~1/111 by delve 9, Dom ~1/231 by 8.
		assertEquals(148, 1 / DelveRates.estimate("Eye of Ayak", 8).getChance(), 1);
		assertEquals(148, 1 / DelveRates.estimate("Eye of Ayak (uncharged)", 8).getChance(), 1);
		assertEquals(111, 1 / DelveRates.estimate("Mokhaiotl cloth", 9).getChance(), 1);
		assertEquals(231, 1 / DelveRates.estimate("Dom", 8).getChance(), 1);
		assertEquals(1350, 1 / DelveRates.estimate("Avernic treads", 4).getChance(), 1);
		// Deeper than 9 keeps rolling at the delve 9 rate.
		assertTrue(DelveRates.estimate("Eye of Ayak", 12).getChance() > DelveRates.estimate("Eye of Ayak", 9).getChance());
		// Depth not known: no single chance, but the per-level range.
		final DelveRates.Estimate unknown = DelveRates.estimate("Eye of Ayak", -1);
		assertTrue(!unknown.hasChance());
		assertEquals(1 / 2000.0, unknown.getPerLevelLow(), 1e-9);
		assertEquals(1 / 540.0, unknown.getPerLevelHigh(), 1e-9);
		assertNull(DelveRates.estimate("Twisted bow", 8));

		final KillCounts k = new KillCounts();
		assertEquals(-1, k.deepestDelve(0, 60_000));
		k.onChat("Delve level: 5 duration: <col=ff0000>1:23</col>. Personal best: 1:01", 1_000);
		assertEquals(5, k.deepestDelve(2_000, 60_000));
		k.onChat("<col=ef1020>Delve level: 8+ (12) duration:</col> 0:58", 3_000);
		assertEquals(12, k.deepestDelve(4_000, 60_000));
		assertEquals(-1, k.deepestDelve(100_000, 60_000));
	}

	@Test
	public void indexMatchesChargedVariants()
	{
		// The log keeps the uncharged sceptre; the chat names the charged one received.
		final ClogIndex idx = new ClogIndex(Arrays.asList(
			new ClogIndex.Page(1, "Other", "Miscellaneous", Arrays.asList(26945, 2366)),
			new ClogIndex.Page(2, "Bosses", "Royal Titans", Collections.singletonList(30759))),
			id -> id == 26945 ? "Pharaoh's sceptre (uncharged)" : id == 2366 ? "Shield left half" : "Giantsoul amulet (uncharged)");
		assertEquals(Collections.singletonList(26945), idx.idsForName("Pharaoh's sceptre"));
		assertEquals(Collections.singletonList(26945), idx.idsForName("Pharaoh's sceptre (uncharged)"));
		assertEquals(Collections.singletonList(30759), idx.idsForName("Giantsoul amulet"));
		assertEquals(Collections.singletonList(2366), idx.idsForName("Shield left half (broken)"));
		assertTrue(idx.idsForName("Pharaoh's").isEmpty());

		// Other forms by RuneLite's variation map, whatever their names: an exact log name still wins.
		final ClogIndex byVariant = new ClogIndex(Collections.singletonList(
			new ClogIndex.Page(1, "Other", "Miscellaneous", Arrays.asList(26945, 2366))),
			id -> id == 26945 ? "Pharaoh's sceptre (uncharged)" : id == 26948 ? "Sceptre of the pharaoh"
				: id == 9044 ? "Shield left half" : "Shield left half",
			id -> id == 26945 ? Arrays.asList(26945, 26948, 9044) : Collections.singletonList(id));
		assertEquals(Collections.singletonList(26945), byVariant.idsForName("Sceptre of the pharaoh"));
		assertEquals(Collections.singletonList(2366), byVariant.idsForName("Shield left half"));
	}
}
