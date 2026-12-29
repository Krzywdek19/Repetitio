import { NavLink, Outlet } from "react-router-dom";
export function Shell() {
  return (
    <div className="shell">
      <header className="shell__bar">
        <NavLink to="/" className="shell__brand">
          Repetitio
        </NavLink>
        <nav>
          <NavLink to="/" end>
            Dashboard
          </NavLink>
          <NavLink to="/subjects">Subjects</NavLink>
          <NavLink to="/notes">Notes</NavLink>
          <NavLink to="/account">Account</NavLink>
        </nav>
      </header>
      <main>
        <Outlet />
      </main>
    </div>
  );
}
