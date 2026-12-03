import { useEffect, useState } from 'react';
import { api } from './api';

const fmt = (iso) =>
  new Date(iso).toLocaleString([], { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

export default function App() {
  const [movies, setMovies] = useState([]);
  const [movie, setMovie] = useState(null);
  const [shows, setShows] = useState([]);
  const [show, setShow] = useState(null);
  const [seats, setSeats] = useState([]);
  const [picked, setPicked] = useState([]);
  const [hold, setHold] = useState(null); // { token, seats, expiresAt }
  const [email, setEmail] = useState('');
  const [now, setNow] = useState(Date.now());
  const [error, setError] = useState('');
  const [confirmation, setConfirmation] = useState(null);

  useEffect(() => { api.movies().then(setMovies).catch((e) => setError(e.message)); }, []);

  // countdown ticker
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(t);
  }, []);

  // refresh seat map every 4s so other customers' holds/bookings show up
  useEffect(() => {
    if (!show) return;
    const load = () => api.seats(show.id).then(setSeats).catch(() => {});
    load();
    const t = setInterval(load, 4000);
    return () => clearInterval(t);
  }, [show]);

  // hold expired on the client side
  useEffect(() => {
    if (hold && now >= hold.expiresAt) {
      setHold(null);
      setPicked([]);
      setError('Your seat hold expired. Please pick your seats again.');
      if (show) api.seats(show.id).then(setSeats);
    }
  }, [now, hold, show]);

  const secondsLeft = hold ? Math.max(0, Math.round((hold.expiresAt - now) / 1000)) : 0;

  async function releaseHold() {
    if (hold && show) {
      try { await api.unlock(show.id, hold.seats, hold.token); } catch { /* it will expire anyway */ }
    }
    setHold(null);
    setPicked([]);
  }

  async function chooseMovie(m) {
    await releaseHold();
    setMovie(m); setShow(null); setSeats([]); setConfirmation(null); setError('');
    setShows(await api.shows(m.id));
  }

  async function chooseShow(s) {
    await releaseHold();
    setShow(s); setConfirmation(null); setError('');
  }

  function toggle(seat) {
    if (hold || seat.status !== 'AVAILABLE') return;
    setPicked((p) => (p.includes(seat.label) ? p.filter((x) => x !== seat.label) : [...p, seat.label]));
  }

  async function holdSeats() {
    setError('');
    try {
      const res = await api.lock(show.id, picked);
      setHold({ token: res.lockToken, seats: res.seats, expiresAt: Date.now() + res.expiresInSeconds * 1000 });
    } catch (e) {
      setError(e.message);
      setPicked([]);
    }
    api.seats(show.id).then(setSeats);
  }

  async function confirm(e) {
    e.preventDefault();
    setError('');
    try {
      const res = await api.book(show.id, hold.seats, hold.token, email);
      setConfirmation(res);
      setHold(null);
      setPicked([]);
      api.seats(show.id).then(setSeats);
    } catch (err) {
      setError(err.message);
      setHold(null);
      setPicked([]);
      api.seats(show.id).then(setSeats);
    }
  }

  const seatClass = (s) => {
    if (hold?.seats.includes(s.label)) return 'seat held';
    if (picked.includes(s.label)) return 'seat picked';
    return `seat ${s.status.toLowerCase()}`;
  };

  const rows = [...new Set(seats.map((s) => s.label[0]))];

  return (
    <div className="app">
      <header><h1>🎬 Movie Booking</h1></header>
      {error && <div className="banner error" onClick={() => setError('')}>{error}</div>}

      <section>
        <h2>1. Pick a movie</h2>
        <div className="cards">
          {movies.map((m) => (
            <button key={m.id} className={`card ${movie?.id === m.id ? 'active' : ''}`} onClick={() => chooseMovie(m)}>
              <strong>{m.title}</strong>
              <span>{m.genre} · {m.durationMinutes} min</span>
            </button>
          ))}
        </div>
      </section>

      {movie && (
        <section>
          <h2>2. Pick a show</h2>
          <div className="cards">
            {shows.map((s) => (
              <button key={s.id} className={`card ${show?.id === s.id ? 'active' : ''}`} onClick={() => chooseShow(s)}>
                <strong>{fmt(s.startTime)}</strong>
                <span>{s.screen} · ₹{s.price}</span>
              </button>
            ))}
          </div>
        </section>
      )}

      {show && !confirmation && (
        <section>
          <h2>3. Pick your seats</h2>
          <div className="screen">SCREEN</div>
          <div className="seatmap">
            {rows.map((r) => (
              <div className="row" key={r}>
                <span className="rowlabel">{r}</span>
                {seats.filter((s) => s.label[0] === r).map((s) => (
                  <button key={s.label} className={seatClass(s)} onClick={() => toggle(s)}
                          disabled={s.status !== 'AVAILABLE' && !hold?.seats.includes(s.label)}>
                    {s.label.slice(1)}
                  </button>
                ))}
              </div>
            ))}
          </div>
          <div className="legend">
            <span><i className="seat available" /> Available</span>
            <span><i className="seat picked" /> Selected</span>
            <span><i className="seat held" /> Your hold</span>
            <span><i className="seat locked" /> Held by others</span>
            <span><i className="seat booked" /> Booked</span>
          </div>

          {!hold && (
            <div className="actions">
              <span>{picked.length ? `${picked.join(', ')} — ₹${picked.length * show.price}` : 'Select up to 10 seats'}</span>
              <button className="primary" disabled={!picked.length} onClick={holdSeats}>Hold seats</button>
            </div>
          )}

          {hold && (
            <form className="actions checkout" onSubmit={confirm}>
              <span>
                Holding <strong>{hold.seats.join(', ')}</strong> — ₹{hold.seats.length * show.price}
                <br />Expires in <strong>{Math.floor(secondsLeft / 60)}:{String(secondsLeft % 60).padStart(2, '0')}</strong>
              </span>
              <input type="email" required placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} />
              <button className="primary" type="submit">Confirm booking</button>
              <button type="button" onClick={releaseHold}>Cancel</button>
            </form>
          )}
        </section>
      )}

      {confirmation && (
        <section className="banner success">
          <h2>✅ Booking confirmed</h2>
          <p>Reference <strong>{confirmation.bookingRef}</strong></p>
          <p>Seats: {confirmation.seats.join(', ')} · Total ₹{confirmation.totalPrice}</p>
          <p>Sent to {confirmation.email}</p>
        </section>
      )}
    </div>
  );
}
