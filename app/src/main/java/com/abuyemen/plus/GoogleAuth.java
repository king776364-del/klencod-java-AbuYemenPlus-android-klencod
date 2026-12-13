package com.abuyemen.plus;

import android.content.Context;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;

public final class GoogleAuth {
    private GoogleAuth() {}

    public static GoogleSignInClient client(Context c) {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(Config.GOOGLE_WEB_CLIENT_ID)
                .requestEmail()
                .build();
        return GoogleSignIn.getClient(c, gso);
    }
}
