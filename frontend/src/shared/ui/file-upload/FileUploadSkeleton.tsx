import {ButtonSkeleton} from '../button';
import styles from './FileUpload.module.css';

/** The button choosing files while it loads, in the same outline. */
export function FileUploadSkeleton() {
    return <div className={styles.zone}><ButtonSkeleton/></div>;
}
