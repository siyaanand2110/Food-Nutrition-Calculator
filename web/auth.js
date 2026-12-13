(() => {
  const API = '/api/auth';
  const byId = id => document.getElementById(id);
  const safeDestination = () => {
    const target = new URLSearchParams(location.search).get('next') || '/dashboard.html#tab-foods';
    return target.startsWith('/') && !target.startsWith('//') && !/^\/(login|register|index)\.html/.test(target)
      ? target : '/dashboard.html#tab-foods';
  };
  const loginForm = byId('loginForm');
  const registerForm = byId('registerForm');
  if (loginForm) {
    byId('showPassword').addEventListener('change', event => {
      byId('loginPassword').type = event.target.checked ? 'text' : 'password';
    });
    fetch(`${API}/session`, { credentials: 'same-origin' }).then(response => {
      if (response.ok) location.replace(safeDestination());
    }).catch(() => {});
    loginForm.addEventListener('submit', async event => {
      event.preventDefault();
      const message = byId('loginMessage');
      const submit = loginForm.querySelector('button[type=submit]');
      message.textContent = 'Signing in…';
      submit.disabled = true;
      try {
        const response = await fetch(`${API}/login`, {
          method: 'POST', credentials: 'same-origin', headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email: byId('loginEmail').value, password: byId('loginPassword').value,
            remember: byId('rememberMe').checked })
        });
        const payload = await response.json();
        if (!response.ok) throw new Error(payload.error || 'Sign in failed.');
        location.replace(safeDestination());
      } catch (error) { message.textContent = error.message; }
      finally { submit.disabled = false; }
    });
  }
  if (registerForm) registerForm.addEventListener('submit', async event => {
    event.preventDefault();
    const message = byId('registerMessage');
    const password = byId('registerPassword').value;
    if (password !== byId('confirmPassword').value) { message.textContent = 'Passwords do not match.'; return; }
    const submit = registerForm.querySelector('button[type=submit]');
    submit.disabled = true;
    message.textContent = 'Creating account…';
    try {
      const response = await fetch(`${API}/register`, {
        method: 'POST', credentials: 'same-origin', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ fullName: byId('registerName').value, email: byId('registerEmail').value,
          password, confirmPassword: byId('confirmPassword').value })
      });
      const payload = await response.json();
      if (!response.ok) throw new Error(payload.error || 'Could not create the account.');
      message.textContent = 'Account created. Redirecting to sign in…';
      setTimeout(() => location.replace('/login.html'), 900);
    } catch (error) { message.textContent = error.message; }
    finally { submit.disabled = false; }
  });
})();
