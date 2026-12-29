import { Link, useNavigate, useParams } from "react-router-dom";
import {
  Collection,
  NameForm,
  Remove,
} from "../../shared/components/Collection";
import { Data } from "../../shared/components/Feedback";
import { useRead } from "../../shared/api/query";
export type Subject = {
  id: string;
  name: string;
  version: number;
  createdAt: string;
};
export function Subjects() {
  const nav = useNavigate();
  return (
    <>
      <h1>Subjects</h1>
      <div className="grid">
        <section>
          <h2>Library</h2>
          <Collection<Subject>
            path="/subjects"
            row={(s) => <Link to={"/subjects/" + s.id}>{s.name}</Link>}
          />
        </section>
        <section>
          <h2>New subject</h2>
          <NameForm<Subject>
            path="/subjects"
            kind="Subject"
            saved={(s) => nav("/subjects/" + s.id)}
          />
        </section>
      </div>
    </>
  );
}
export function SubjectPage() {
  const path = "/subjects/" + useParams().subject;
  const q = useRead<Subject>(path);
  const nav = useNavigate();
  return (
    <Data query={q}>
      {(s) => (
        <>
          <h1>{s.name}</h1>
          <div className="row">
            <Link className="button" to="notes">
              Notes
            </Link>
            <Link className="button" to="decks">
              Decks
            </Link>
          </div>
          <section>
            <NameForm
              key={s.id + ":" + s.version}
              item={s}
              kind="Subject"
              path={path}
              saved={() => q.refetch()}
            />
            <p>
              Deletion removes notes, decks and cards. Review or planning
              history prevents deletion.
            </p>
            <Remove
              label="subject"
              path={path}
              warning="Delete this subject and all its material?"
              done={() => nav("/subjects")}
            />
          </section>
        </>
      )}
    </Data>
  );
}
