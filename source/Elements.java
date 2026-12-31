package taiga;

final class Elements {
    enum Reaction { NONE, CHAIN, FREEZE, SHATTER, STEAM, CURSE, BLOOM, JUDGMENT }
    static Reaction combine(int old,int next,boolean heavy){
        if(old==1 && heavy)return Reaction.SHATTER;
        int pair=(1<<next)|(old<0?0:1<<old);
        return switch(pair){
            case 68 -> Reaction.CHAIN;
            case 66 -> Reaction.FREEZE;
            case 65 -> Reaction.STEAM;
            case 17 -> Reaction.CURSE;
            case 72 -> Reaction.BLOOM;
            case 36 -> Reaction.JUDGMENT;
            default -> Reaction.NONE;
        };
    }
}
