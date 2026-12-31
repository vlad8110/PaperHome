package dev.vlad.paperhome;

/** One explicit launch, at most one attempt. Unknown or conflicting state is read-only. */
final class WirelessAction {
    private boolean attempted;
    boolean enable(int systemState,boolean checked,boolean addressVisible){
        if(attempted || systemState!=0 || checked || addressVisible)return false;
        attempted=true;
        return true;
    }
}
