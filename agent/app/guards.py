"""Safety checks written in plain code, so the LLM cannot skip them. English and Hinglish."""
import re

# Spring understands English names, so Hindi words are translated here.
_HINDI = {"moongfali": "peanut", "mungfali": "peanut", "kaju": "cashew", "badam": "almond", "akhrot": "walnut",
          "pista": "pistachio", "doodh": "milk", "dudh": "milk", "gehu": "wheat", "gehun": "wheat", "maida": "wheat",
          "anda": "egg", "ande": "egg", "jhinga": "shrimp", "sarson": "mustard", "til": "sesame"}
_WORD = (r"(?:peanuts?|groundnuts?|tree[ -]?nuts?|nuts?|cashews?|almonds?|walnuts?|pistachios?|dairy|milk|lactose"
         r"|gluten|wheat|soya?|eggs?|shellfish|shrimps?|mustard|sesame|" + "|".join(_HINDI) + ")")
_LIST = rf"{_WORD}(?:(?:\s*(?:,|/|&|\band\b|\bor\b|\baur\b|\bya\b)\s*)+(?:no\s+|any\s+)?{_WORD})*\b"
_BEFORE = re.compile(
    rf"\b(?:no|without|avoid|skip|bina|allergic to|allergy to|intolerant to|free of|can'?t (?:eat|have))\s+(?:any\s+)?({_LIST})",
    re.I)
_AFTER = re.compile(
    rf"\b({_LIST})[ -]*(?:se\s+|ki\s+|ka\s+)?(?:free|allerg\w*|intoleran\w*|nahi+n?|nai|mat|(?:ke\s+)?bina)\b", re.I)


def mentioned_allergens(text: str) -> set[str]:
    """'no nuts or eggs' -> {'nuts', 'eggs'}; 'moongfali nahi' -> {'peanut'}. Spring does the final naming."""
    found: set[str] = set()
    for match in [*_BEFORE.finditer(text), *_AFTER.finditer(text)]:
        for word in re.findall(rf"\b{_WORD}\b", match.group(1), re.I):
            found.add(_HINDI.get(word.lower(), word.lower()))
    return found


_YES = (r"(?:yes|yeah|yep|yup|y|ok|okay|sure|confirm(?:ed)?|proceed|go ahead|do it"
        r"|(?:place|order) (?:it|the order|my order|this|now)"
        r"|haa+n|han|ji|bilkul|the+k hai|thik hai|(?:order |confirm )?kar (?:do|dijiye)|mangwa do)")
_CLEAR_YES = re.compile(rf"(?:please )?{_YES}(?: (?:{_YES}|please|thanks|thank you))*")


def is_clear_yes(text: str) -> bool:
    """'Yes, please!' and 'haan kar do' are a yes. 'Yes but make it two' is not."""
    words = re.sub(r"[^\w\s]", " ", text.lower())
    return _CLEAR_YES.fullmatch(" ".join(words.split())) is not None
