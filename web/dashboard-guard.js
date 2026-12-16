/* The Java server also protects dashboard HTML. This client guard covers
   browser restores and static preview hosts that do not apply server routes. */
(() => {
    const root = document.documentElement;
    const destination = `${location.pathname}${location.search}${location.hash}`;
    const showLogin = () => location.replace(`/login.html?next=${encodeURIComponent(destination)}`);

    const verifySession = () => {
        root.classList.add('auth-check-pending');
        fetch('/api/auth/session', { credentials: 'same-origin', cache: 'no-store' })
            .then(response => {
                if (!response.ok) {
                    showLogin();
                    return;
                }
                root.classList.remove('auth-check-pending');
            })
            .catch(showLogin);
    };

    verifySession();
    window.addEventListener('pageshow', event => {
        if (event.persisted) verifySession();
    });
})();
