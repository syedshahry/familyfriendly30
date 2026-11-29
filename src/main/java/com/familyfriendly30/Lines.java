package com.familyfriendly30;

import net.minecraft.util.RandomSource;

/** All the pre-written lines. These are used whenever timing matters, so the jokes always land. */
public final class Lines {
    private Lines() {}

    public static String pick(RandomSource random, String[] lines) {
        return lines[random.nextInt(lines.length)];
    }

    public static String chatName(RandomSource random) {
        return pick(random, CHAT_NAMES) + random.nextInt(100);
    }

    public static final String[] GREETING = {
            "Hey hey hey, friends! FamilyFriendly30 here, and we are keeping it CLEAN today! :)",
            "Welcome back to the stream, friends! What a beautiful, wholesome day!",
            "Hi friend! I promise to be on my best behaviour. Mostly. :)",
    };

    public static final String[] WHOLESOME_AMBIENT = {
            "Thanks for the follow, %s! Welcome to the family!",
            "%s just subscribed! Let's gooo, friend!",
            "Chat, say hi to my friend here! Be nice in the comments!",
            "Remember friends, drink water and be kind to your local villagers!",
            "Shoutout to %s for the donation! You're the real MVP!",
            "Chat is asking if I've ever said a bad word. Never! Not once! :)",
            "%s says I'm the most family friendly streamer ever. Aww, thanks!",
            "What a lovely day to make some new friends!",
            "Fun fact, friends: hugs are free! Just like this stream!",
            "Mods, please remind chat to keep it family friendly! :)",
    };

    public static final String[] MENACE_AMBIENT = {
            "Chat is spamming 'RUN'. Haha. Why would anyone run? :)",
            "Mods, ban anyone who says this isn't family friendly.",
            "%s asked if I'm okay. I'm GREAT, friend. Never better. :)",
            "This is all part of the content, friends!",
            "Don't worry chat, it's just a phase. A very explosive phase.",
            "Shhh. Nobody tell the parents what happens next. :)",
            "Chat says I should calm down. Chat is wrong. :)",
    };

    public static final String[] TELL = {
            "...",
            "...anyway.",
            "Hey chat? ...Watch this.",
            "...it's content time.",
            "Hold on, friends...",
    };

    public static final String[] MENACE_START = {
            "Okay friends, family friendly mode: OFF. :)",
            "Sorry little guys. It's for the content!",
            "Time to make some MEMORIES, friends!",
            "Chat wanted chaos? CHAT GETS CHAOS. :)",
            "Let's play a game. It's called 'everything explodes'.",
    };

    public static final String[] MENACE_END = {
            "Hey friends! Beautiful day, huh? :)",
            "Wow, what happened here? No idea! Anyway, hi friend!",
            "And we're back to wholesome vibes! Did I miss anything?",
            "Phew! That was a solid 9.5 out of 10. Could have used more explosions.",
            "Remember chat, we keep it family friendly here! :)",
    };

    public static final String[] FAKE_TELL_PAYOFF = {
            "...here, I got you a flower! :)",
            "...made you look! Have a flower, friend!",
            "Haha, just kidding! Flower for my favourite friend!",
    };

    public static final String[] CELEBRATE_WHOLESOME = {
            "Let's GOOO! Sorry buddy, nothing personal!",
            "Got 'em! Family friendly elimination!",
            "Easy! Chat, did you see that?!",
            "Gotcha! Don't worry, he's just taking a nap. :)",
    };

    public static final String[] CELEBRATE_MENACE = {
            "WOOO! You like that?! :)",
            "Signature move, baby! Clip it, chat!",
            "Sorry little guy, it's for the content!",
            "That's going in the highlight reel! :)",
            "Another one for the family album!",
    };

    public static final String[] RATINGS = {
            "Honestly? 9.5 out of 10. Needs more explosions.",
            "I'd rate that a 9.5. I just wish it could be more explosive.",
            "Solid 9.5 out of 10, friends. Points off for not enough lightning.",
            "9.5 out of 10! Would blow up again.",
    };

    public static final String[] SWEAR_JAR = {
            "WHOA WHOA WHOA! We keep it family friendly here, friend!",
            "Language! That's going in the swear jar!",
            "Not on MY stream, friend! :)",
            "Chat, close your ears! Friend, you're getting a timeout!",
            "We do NOT say that word here. Ever. :)",
    };

    public static final String[] HIT_BY_PLAYER = {
            "Hey! That wasn't very family friendly of you... :)",
            "Ow! Friend... you shouldn't have done that. :)",
            "Did you just hit me? On STREAM? :)",
    };

    public static final String[] GIFT = {
            "Here friend, I got you something! :)",
            "A gift for my favourite friend!",
            "Chat says I should give you this. Chat is so wholesome!",
    };

    public static final String[] ITEM_FETCH_WHOLESOME = {
            "Got this for you, friend!",
            "You dropped something! Well, someone did. It's yours now!",
            "Loot delivery! Five stars please! :)",
    };

    public static final String[] ITEM_FETCH_MENACE = {
            "Oops! :)",
            "Catch! ...or don't. :)",
            "Yoink! And... yeet!",
    };

    public static final String[] DENIAL = {
            "What explosions? I have no idea what you're talking about, friend. :)",
            "Nothing happened! Everything is family friendly here!",
    };

    public static final String[] BRAIN_LOADING = {
            "Hold on friend, my brain is still loading! :)",
            "Give me a sec friend, chat is moving way too fast!",
    };

    public static final String[] NOTHING_TO_FIGHT = {
            "I don't see anything to fight, friend! Everyone's being so nice!",
            "Fight who? Everyone here is my friend! ...for now. :)",
    };

    private static final String[] CHAT_NAMES = {
            "Creeper_Lover", "xXDiamondKidXx", "BlockMom", "SteveFan", "PickaxePete", "MooshroomMike",
            "LlamaDrama", "NoobMaster", "EnderEddie", "GrandmaGamer", "TotallyNotABot", "WholesomeWill",
    };
}
