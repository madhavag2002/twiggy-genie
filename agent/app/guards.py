"""Safety checks written in plain code, so the LLM cannot skip them."""
import re

_WORD = (r"(?:peanuts?|groundnuts?|tree[ -]?nuts?|nuts?|cashews?|almonds?|walnuts?|pistachios?|dairy|milk|lactose"
         r"|gluten|wheat|soya?|eggs?|shellfish|shrimps?|mustard|sesame)")
_LIST = rf"{_WORD}(?:(?:\s*(?:,|/|&|\band\b|\bor\b)\s*)+(?:no\s+|any\s+)?{_WORD})*\b"
_BEFORE = re.compile(
    rf"\b(?:no|without|avoid|skip|allergic to|allergy to|intolerant to|free of|can'?t (?:eat|have))\s+(?:any\s+)?({_LIST})",
    re.I)
_AFTER = re.compile(rf"\b({_WORD})[ -]*(?:free|allerg\w*|intoleran\w*)\b", re.I)


def mentioned_allergens(text: str) -> set[str]:
    """'no nuts or eggs, gluten-free' -> {'nuts', 'eggs', 'gluten'}. Spring turns these into its own names."""
    found: set[str] = set()
    for match in [*_BEFORE.finditer(text), *_AFTER.finditer(text)]:
        found.update(w.lower() for w in re.findall(rf"\b{_WORD}\b", match.group(1), re.I))
    return found


_YES = (r"(?:yes|yeah|yep|yup|y|ok|okay|sure|confirm(?:ed)?|haan|han|ji|proceed|go ahead|do it"
        r"|(?:place|order) (?:it|the order|my order|this|now))")
_CLEAR_YES = re.compile(rf"(?:please )?{_YES}(?: (?:{_YES}|please|thanks|thank you))*")


def is_clear_yes(text: str) -> bool:
    """'Yes, please!' is a yes. 'Yes but make it two' is not."""
    words = re.sub(r"[^\w\s]", " ", text.lower())
    return _CLEAR_YES.fullmatch(" ".join(words.split())) is not None
