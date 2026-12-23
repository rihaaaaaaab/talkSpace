package com.talkspace.app.core;

import androidx.annotation.LayoutRes;
import androidx.fragment.app.Fragment;

import com.talkspace.app.core.util.Evenements;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Onglet de l'écran principal. Délègue à BaseActivity en vérifiant que la vue existe toujours. */
public abstract class BaseFragment extends Fragment {

    private final Runnable ecouteur = this::rafraichir;

    protected BaseFragment(@LayoutRes int layout) {
        super(layout);
    }

    @Override
    public void onResume() {
        super.onResume();
        Evenements.ecouter(ecouteur);
        rafraichir();
    }

    @Override
    public void onPause() {
        Evenements.arreter(ecouteur);
        super.onPause();
    }

    protected abstract void rafraichir();

    protected BaseActivity ecran() {
        return (BaseActivity) requireActivity();
    }

    protected long moi() {
        return ecran().moi();
    }

    protected <T> void charger(Callable<T> travail, Consumer<T> succes) {
        ecran().charger(travail, r -> {
            if (getView() != null) succes.accept(r);
        });
    }
}
